# This is the source code of the exteraGram plugins SDK.
#
# We do not and cannot prevent the use of our code,
# but be respectful and credit the original author.
#
# Copyright @exteraGram, 2022-2026
#
# Licensed under the GNU GPL v. 3 or later, with the additional terms
# in ADDITIONAL_TERMS.md at the root of the repository.

__version__ = "1.4.6.5"
version = (1, 4, 6, 5)
version_str = __version__

__beta__ = False
beta = __beta__


import importlib.abc
import inspect
from pathlib import Path
import sys

_SAFE_MODE_IMPORTER_TAG = "extera.plugins_pysdk.SafeModeImporter"

class SafeModeImporter(importlib.abc.MetaPathFinder, importlib.abc.Loader):
    IS_OLD_VERSION = False
    I = False
    E = False

    @staticmethod
    def _get_caller_plugin_root():
        try:
            stack = inspect.stack()
            for frame_info in stack:
                if (frame_info.filename.endswith("importlib/_bootstrap.py") or
                        frame_info.frame.f_globals.get("__name__", "").startswith("importlib")):
                    continue

                caller_path = frame_info.filename
                if caller_path and caller_path != "<string>":
                    path = Path(caller_path).resolve()
                    for parent in path.parents:
                        if parent.name == "plugins":
                            return parent
            return None
        except Exception:
            return None

    def find_spec(self, fullname, path, target=...):
        plugin_root = self._get_caller_plugin_root()
        if plugin_root:
            if self.IS_OLD_VERSION:
                raise Exception("Please update app to v12.5.1")
            raise Exception("Safe mode enabled")
    
    @classmethod
    def c(cls): # check state
        caller_is_plugin = False
        try:
            frame = sys._getframe(1)
            lvl = 1
            while frame and not caller_is_plugin:
                filename = str(frame.f_code.co_filename)
                caller_is_plugin = filename.startswith("plugins\\") or filename.startswith("plugins/") or filename.startswith("ElyxPlugins")
                frame = frame.f_back
                lvl += 1
        except:
            pass

        if not cls.I and caller_is_plugin:
            raise RuntimeError("SDK not initialized.")
        
        if cls.E:
            if cls.IS_OLD_VERSION:
                raise RuntimeError("App version is too old. Please update app to last stable version.")
            raise RuntimeError("Safe mode enabled")

Z = SafeModeImporter.INSTANCE = SafeModeImporter()
Z.__safe_mode_importer_tag__ = _SAFE_MODE_IMPORTER_TAG
class X:
    BUILD_VERSION = None


def _is_safe_mode_importer_entry(entry):
    if entry is Z:
        return True

    try:
        if getattr(entry, "__safe_mode_importer_tag__", None) == _SAFE_MODE_IMPORTER_TAG:
            return True
    except Exception:
        pass

    try:
        entry_cls = entry.__class__
        if (
            entry_cls.__name__ == "SafeModeImporter" and
            entry_cls.__module__ == __name__
        ):
            return True
    except Exception:
        pass

    return False

def _remove_safe_mode_importers():
    sys.meta_path[:] = [
        entry for entry in sys.meta_path
        if not _is_safe_mode_importer_entry(entry)
    ]

def _reset_state():
    SafeModeImporter.IS_OLD_VERSION = False
    SafeModeImporter.I = False
    SafeModeImporter.E = False

def check_safemode():
    try:
        from by.aprelteam.fossgram.plugins import PluginPrefsKt
        from org.telegram.messenger import BuildVars

        if BuildVars.BUILD_VERSION < 65819:
            sys.meta_path.insert(0, Z)
            SafeModeImporter.IS_OLD_VERSION = SafeModeImporter.E = True
            return False

        if PluginPrefsKt.getPluginsSafeMode():
            sys.meta_path.insert(0, Z)
            SafeModeImporter.E = True
            return False
    except Exception:
        # If we cannot read host safe-mode state (e.g. class lookup issue),
        # do not block SDK startup for all plugins.
        import traceback
        sys.stderr.write("[Plugins-PySdk] check_safemode failed, continuing: " + traceback.format_exc())
    return True

def _unhook_all():
    for unhook in getattr(SafeModeImporter, "_hooks", []) or []:
        try:
            if unhook:
                unhook.unhook()
        except Exception:
            pass
    SafeModeImporter._hooks = []


def setup_hooks():
    """Install SDK hooks.

    Must stay idempotent: a previous initialization attempt may have
    installed hooks and then failed, and a restart would otherwise stack
    a second set of hooks on top of the stale ones.
    """
    from org.telegram.messenger import BuildVars
    _unhook_all()
    unhooks = []

    try:
        from by.aprelteam.fossgram.plugins import PluginsController
        from java.lang import String
        from de.robv.android.xposed import XposedBridge
        from by.aprelteam.fossgram.plugins.xposed import PyMethodHook

        if BuildVars.BUILD_VERSION < 66999:
            from by.aprelteam.fossgram.plugins import PythonPluginsEngine
            from com.chaquo.python import PyObject
            from plugins_utils.classes import Base, java_subclass, jmvelmethod
            from java.lang import Object

            @java_subclass(Object)
            class _PyObjectHookBridge(Base):
                setResultPyObject = jmvelmethod(
                    name="setResultPyObject",
                    return_type="void",
                    arguments=[
                        ("param", "de.robv.android.xposed.XC_MethodHook$MethodHookParam"),
                        ("result", "com.chaquo.python.PyObject"),
                    ],
                    modifiers="public static",
                    code="param.setResult(result);",
                )
            
            bridge = _PyObjectHookBridge.new_java_instance()

            class FindPluginClass:
                def before_hooked_method(self, param):
                    bridge.setResultPyObject(
                        param,
                        param.thisObject.basePluginClass._findPluginClass(param.args[0]),
                    )

            unhooks.append(XposedBridge.hookMethod(
                PythonPluginsEngine.getClass().getDeclaredMethod("findPluginClass", PyObject.getClass()),
                PyMethodHook("<plugins-sdk>", FindPluginClass())
            ))

        class CleanupPluginHook:
            def before_hooked_method(self, param):
                if id := param.args[0]:
                    param.thisObject.engines.get("python").basePluginClass._cleanup(id)
  
        unhooks.append(XposedBridge.hookMethod(
            PluginsController.getClass().getDeclaredMethod("cleanupPlugin", String.getClass()),
            PyMethodHook("<plugins-sdk>", CleanupPluginHook())
        ))
    except:
        for unhook in unhooks:
            if unhook:
                unhook.unhook()
        raise

    SafeModeImporter._hooks = unhooks

__last_error__ = ""


def __start__():
    global __last_error__
    try:
        _remove_safe_mode_importers()
        _reset_state()
        if check_safemode():
            try:
                from org.telegram.messenger import BuildVars
                X.BUILD_VERSION = BuildVars.BUILD_VERSION
            except Exception:
                X.BUILD_VERSION = None
            try:
                setup_hooks()
            except Exception:
                import traceback
                sys.stderr.write("[Plugins-PySdk] setup_hooks failed: " + traceback.format_exc())
            try:
                if X.BUILD_VERSION is None or X.BUILD_VERSION >= 66999:
                    import elyxcore
                    elyxcore._setup()
            except Exception:
                import traceback
                sys.stderr.write("[Plugins-PySdk] elyxcore setup failed: " + traceback.format_exc())

        SafeModeImporter.I = True
        __last_error__ = ""
        return True
    except:
        import traceback
        __last_error__ = traceback.format_exc()
        try:
            from by.aprelteam.fossgram.plugins.utils import AppUtils
            AppUtils.log("[Plugins-PySdk] Failed to initialize sdk: " + __last_error__)
        except Exception:
            sys.stderr.write("[Plugins-PySdk] Failed to initialize sdk: " + __last_error__)
        return False


def __stop__():
    # Teardown must never go through the safe-mode guards: a stale
    # SafeModeImporter.E=True from an earlier safe-mode start would make
    # "import plugins_utils.lifecycle" raise "Safe mode enabled" and leave
    # the whole SDK half-torn-down, which then breaks every restart.
    _remove_safe_mode_importers()
    _reset_state()

    try:
        from plugins_utils.lifecycle import stop_all
        stop_all()
    except:
        import traceback
        sys.stderr.write(traceback.format_exc())

    try:
        _unhook_all()

        from file_utils import FilesController
        FilesController._stop()

        if X.BUILD_VERSION >= 66999:
            from intents import IntentsManager
            IntentsManager._stop()

            import elyxcore
            elyxcore._stop()
    except:
        import traceback
        sys.stderr.write(traceback.format_exc())
    finally:
        SafeModeImporter._hooks = []
        _reset_state()
