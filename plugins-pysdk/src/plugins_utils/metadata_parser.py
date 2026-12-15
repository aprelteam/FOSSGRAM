# This is the source code of the exteraGram plugins SDK.
#
# We do not and cannot prevent the use of our code,
# but be respectful and credit the original author.
#
# Copyright @exteraGram, 2022-2026
#
# Licensed under the GNU GPL v. 3 or later, with the additional terms
# in ADDITIONAL_TERMS.md at the root of the repository.

import ast
import gzip
import io
import os
import tempfile
import tokenize
import traceback
import zipfile

MAX_SOURCE_BYTES = 64 * 1024 * 1024
MAX_STATEMENT_CHARS = 64 * 1024

ZIP_MAGIC = b"PK\x03\x04"
GZIP_MAGIC = b"\x1f\x8b"

ALLOWED_KEYS = {
    "__id__", "__name__",
    "__description__", "__author__",
    "__version__", "__icon__",
    "__min_version__", "__requirements__",
    "__app_version__", "__sdk_version__",
    "__category__"
}


def _metadata_statements(source):
    lines = source.splitlines(keepends=True)
    indent = 0
    start = None
    line_start = True
    for token in tokenize.generate_tokens(io.StringIO(source).readline):
        if token.type == tokenize.INDENT:
            indent += 1
            continue
        if token.type == tokenize.DEDENT:
            indent -= 1
            continue
        if token.type in (tokenize.NEWLINE, tokenize.ENDMARKER):
            if start is not None:
                (start_row, start_col), (end_row, end_col) = start, token.end
                if end_row == start_row:
                    text = lines[start_row - 1][start_col:end_col]
                else:
                    text = lines[start_row - 1][start_col:] + "".join(lines[start_row:end_row - 1]) + lines[end_row - 1][:end_col]
                if len(text) <= MAX_STATEMENT_CHARS:
                    yield text
                start = None
            line_start = True
            continue
        elif token.type in (tokenize.NL, tokenize.COMMENT):
            continue
        elif line_start and indent == 0 and token.type == tokenize.NAME and token.string in ALLOWED_KEYS:
            start = token.start
        line_start = False


def _pick_python_member(names):
    py = [
        name for name in names
        if name.lower().endswith(".py") and "__pycache__" not in name.lower()
    ]
    if not py:
        return None

    def key(name):
        base = name.rsplit("/", 1)[-1].lower()
        if base in ("plugin.py", "main.py"):
            return (0 if base == "plugin.py" else 1, -len(name))
        return (2, -len(name))

    return sorted(py, key=key)[0]


def _metadata_from_temp(temp_path):
    try:
        return get_metadata(temp_path)
    finally:
        try:
            os.remove(temp_path)
        except OSError:
            pass


def _metadata_from_zip(file_path):
    try:
        with zipfile.ZipFile(file_path) as archive:
            member_name = _pick_python_member(archive.namelist())
            if member_name is None:
                return {}
            info = archive.getinfo(member_name)
            if info.file_size > MAX_SOURCE_BYTES:
                raise ValueError("file is too large")
            data = archive.read(member_name)
    except zipfile.BadZipFile as e:
        raise ValueError(f"invalid plugin archive: {e}") from e

    if len(data) > MAX_SOURCE_BYTES:
        raise ValueError("file is too large")

    fd, temp_path = tempfile.mkstemp(suffix=".plugin")
    try:
        with os.fdopen(fd, "wb") as output:
            output.write(data)
    except Exception:
        try:
            os.close(fd)
        except OSError:
            pass
        raise
    return _metadata_from_temp(temp_path)


def _metadata_from_gzip(file_path):
    if os.path.getsize(file_path) > MAX_SOURCE_BYTES:
        raise ValueError("file is too large")

    fd, temp_path = tempfile.mkstemp(suffix=".plugin")
    os.close(fd)
    try:
        with gzip.open(file_path, "rb") as source:
            data = source.read(MAX_SOURCE_BYTES + 1)
        if len(data) > MAX_SOURCE_BYTES:
            raise ValueError("file is too large")
        with open(temp_path, "wb") as output:
            output.write(data)
    except Exception:
        try:
            os.remove(temp_path)
        except OSError:
            pass
        raise
    return _metadata_from_temp(temp_path)


def get_metadata(file_path):
    metadata = {}

    try:
        if os.path.getsize(file_path) > MAX_SOURCE_BYTES:
            raise ValueError("file is too large")

        with open(file_path, "rb") as probe:
            prefix = probe.read(4)

        if prefix.startswith(ZIP_MAGIC):
            return _metadata_from_zip(file_path)
        if prefix.startswith(GZIP_MAGIC):
            return _metadata_from_gzip(file_path)

        # tokenize.open honors PEP-263 encoding markers while rejecting truly
        # binary input with a clear error instead of UnicodeDecodeError 0x8b.
        with tokenize.open(file_path) as f:
            source = f.read()

        for statement in _metadata_statements(source):
            try:
                tree = ast.parse(statement, filename=file_path)
            except (SyntaxError, ValueError, MemoryError, RecursionError):
                continue

            for node in ast.iter_child_nodes(tree):
                if isinstance(node, ast.Assign):
                    for target in node.targets:
                        if isinstance(target, ast.Name) and target.id in ALLOWED_KEYS:
                            key = target.id[2:-2]
                            if isinstance(node.value, ast.Constant):
                                metadata[key] = node.value.value
                            elif isinstance(node.value, ast.List):
                                try:
                                    items = [elt.value for elt in node.value.elts if isinstance(elt, ast.Constant)]
                                    metadata[key] = ",".join(map(str, items))
                                except:
                                    pass

    except Exception as e:
        raise Exception(f"Failed to parse metadata: {e}\n{traceback.format_exc()}")

    if "min_version" in metadata:
        metadata.setdefault("app_version", ">=" + str(metadata.pop("min_version")))

    return metadata
