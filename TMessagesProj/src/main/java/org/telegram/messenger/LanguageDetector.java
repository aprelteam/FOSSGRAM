package org.telegram.messenger;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * FOSS replacement for the ML Kit based language detector.
 * Uses lightweight script analysis and function-word scoring instead of Google Play Services.
 */
public class LanguageDetector {
    public interface StringCallback {
        void run(String str);
    }

    public interface ExceptionCallback {
        void run(Exception e);
    }

    public static final String UNDETERMINED = "und";

    private static final Map<String, String[]> LATIN_STOP_WORDS = new HashMap<>();

    static {
        LATIN_STOP_WORDS.put("en", new String[]{"the", "and", "you", "that", "this", "with", "have", "not", "for", "are", "was", "but", "they", "what", "your"});
        LATIN_STOP_WORDS.put("de", new String[]{"der", "die", "das", "und", "ist", "nicht", "ich", "sie", "mit", "ein", "eine", "auch", "auf", "wir", "haben", "werden"});
        LATIN_STOP_WORDS.put("fr", new String[]{"le", "la", "les", "et", "est", "que", "qui", "pour", "pas", "dans", "une", "des", "nous", "vous", "avec", "sur"});
        LATIN_STOP_WORDS.put("es", new String[]{"el", "los", "las", "que", "y", "es", "por", "para", "con", "una", "del", "pero", "como", "más", "este", "esto"});
        LATIN_STOP_WORDS.put("it", new String[]{"il", "che", "di", "e", "la", "per", "una", "con", "non", "sono", "questo", "della", "anche", "come", "più", "gli"});
        LATIN_STOP_WORDS.put("pt", new String[]{"o", "os", "que", "e", "do", "da", "em", "para", "com", "uma", "não", "por", "mais", "como", "você", "isso"});
        LATIN_STOP_WORDS.put("nl", new String[]{"de", "het", "een", "en", "van", "is", "dat", "niet", "op", "te", "zijn", "met", "voor", "maar", "ook", "dit"});
        LATIN_STOP_WORDS.put("pl", new String[]{"i", "jest", "nie", "się", "na", "to", "że", "z", "do", "w", "jak", "ale", "tak", "jestem", "bardzo"});
        LATIN_STOP_WORDS.put("tr", new String[]{"ve", "bir", "bu", "için", "ile", "değil", "çok", "daha", "olarak", "var", "yok", "ben", "sen", "ama", "gibi"});
        LATIN_STOP_WORDS.put("id", new String[]{"dan", "yang", "di", "itu", "ini", "dengan", "untuk", "tidak", "dari", "akan", "adalah", "saya", "kamu", "bisa", "ada"});
        LATIN_STOP_WORDS.put("vi", new String[]{"và", "là", "của", "không", "có", "được", "trong", "một", "cho", "này", "với", "người", "những", "để", "tôi"});
        LATIN_STOP_WORDS.put("ro", new String[]{"și", "este", "care", "nu", "cu", "pentru", "din", "sunt", "mai", "dar", "sau", "acest", "fost", "foarte", "aici"});
        LATIN_STOP_WORDS.put("cs", new String[]{"a", "je", "se", "na", "to", "že", "v", "s", "do", "jak", "ale", "tak", "pro", "není", "jsem"});
        LATIN_STOP_WORDS.put("sv", new String[]{"och", "att", "det", "som", "är", "en", "ett", "på", "för", "med", "inte", "den", "har", "var", "jag"});
        LATIN_STOP_WORDS.put("da", new String[]{"og", "at", "det", "er", "en", "et", "på", "for", "med", "ikke", "den", "har", "var", "jeg", "til"});
        LATIN_STOP_WORDS.put("fi", new String[]{"ja", "on", "ei", "että", "se", "en", "oli", "hän", "mutta", "kun", "niin", "myös", "tai", "ovat"});
        LATIN_STOP_WORDS.put("hu", new String[]{"a", "az", "és", "nem", "hogy", "van", "egy", "is", "de", "már", "csak", "még", "meg", "volt"});
        LATIN_STOP_WORDS.put("hr", new String[]{"je", "i", "na", "se", "da", "u", "su", "za", "ne", "to", "koji", "ali", "kao", "sam", "nije"});
    }

    public static boolean hasSupport() {
        return true;
    }

    public static void detectLanguage(String text, StringCallback onSuccess, ExceptionCallback onFail) {
        detectLanguage(text, onSuccess, onFail, false);
    }

    public static void detectLanguage(String text, StringCallback onSuccess, ExceptionCallback onFail, boolean initializeFirst) {
        try {
            final String language = detect(text);
            Utilities.globalQueue.postRunnable(() -> {
                if (onSuccess != null) {
                    onSuccess.run(language);
                }
            });
        } catch (Throwable t) {
            FileLog.e(t, false);
            if (onFail != null) {
                onFail.run(t instanceof Exception ? (Exception) t : null);
            }
        }
    }

    public static String detect(String text) {
        if (text == null) {
            return UNDETERMINED;
        }
        int cyrillic = 0, latin = 0, greek = 0, arabic = 0, hebrew = 0, devanagari = 0, han = 0, kana = 0, hangul = 0, thai = 0;
        int ukrainian = 0, belarusian = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            Character.UnicodeBlock block = Character.UnicodeBlock.of(c);
            if (block == null) {
                continue;
            }
            if (block == Character.UnicodeBlock.CYRILLIC) {
                cyrillic++;
                if (c == 'і' || c == 'ї' || c == 'є' || c == 'ґ' || c == 'І' || c == 'Ї' || c == 'Є' || c == 'Ґ') {
                    ukrainian++;
                }
                if (c == 'ў' || c == 'Ў') {
                    belarusian++;
                }
            } else if (block == Character.UnicodeBlock.BASIC_LATIN
                    || block == Character.UnicodeBlock.LATIN_1_SUPPLEMENT
                    || block == Character.UnicodeBlock.LATIN_EXTENDED_A
                    || block == Character.UnicodeBlock.LATIN_EXTENDED_B
                    || block == Character.UnicodeBlock.LATIN_EXTENDED_ADDITIONAL) {
                if (Character.isLetter(c)) {
                    latin++;
                }
            } else if (block == Character.UnicodeBlock.GREEK || block == Character.UnicodeBlock.GREEK_EXTENDED) {
                greek++;
            } else if (block == Character.UnicodeBlock.ARABIC) {
                arabic++;
            } else if (block == Character.UnicodeBlock.HEBREW) {
                hebrew++;
            } else if (block == Character.UnicodeBlock.DEVANAGARI) {
                devanagari++;
            } else if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                    || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A
                    || block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS) {
                han++;
            } else if (block == Character.UnicodeBlock.HIRAGANA || block == Character.UnicodeBlock.KATAKANA) {
                kana++;
            } else if (block == Character.UnicodeBlock.HANGUL_SYLLABLES || block == Character.UnicodeBlock.HANGUL_JAMO) {
                hangul++;
            } else if (block == Character.UnicodeBlock.THAI) {
                thai++;
            }
        }

        if (kana > 0 && kana >= han / 2) {
            return "ja";
        }
        if (hangul > 0) {
            return "ko";
        }
        if (han > 0 && han >= kana) {
            return "zh";
        }
        if (arabic > 0) {
            return "ar";
        }
        if (hebrew > 0) {
            return "he";
        }
        if (greek > 0) {
            return "el";
        }
        if (devanagari > 0) {
            return "hi";
        }
        if (thai > 0) {
            return "th";
        }
        if (cyrillic > 0 && cyrillic >= latin) {
            if (ukrainian > 0) {
                return "uk";
            }
            if (belarusian > 0) {
                return "be";
            }
            return "ru";
        }
        if (latin > 0) {
            return detectLatin(text);
        }
        return UNDETERMINED;
    }

    private static String detectLatin(String text) {
        String[] words = text.toLowerCase(Locale.ROOT).split("[^\\p{L}']+");
        HashMap<String, Integer> scores = new HashMap<>();
        for (String word : words) {
            if (word.length() == 0) {
                continue;
            }
            for (Map.Entry<String, String[]> entry : LATIN_STOP_WORDS.entrySet()) {
                for (String stopWord : entry.getValue()) {
                    if (word.equals(stopWord)) {
                        scores.put(entry.getKey(), scores.getOrDefault(entry.getKey(), 0) + 2);
                        break;
                    }
                }
            }
        }
        // distinctive characters
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("ß") || lower.contains("ä") || lower.contains("ö") || lower.contains("ü")) {
            scores.put("de", scores.getOrDefault("de", 0) + 3);
        }
        if (lower.contains("ñ") || lower.contains("¿") || lower.contains("¡")) {
            scores.put("es", scores.getOrDefault("es", 0) + 4);
        }
        if (lower.contains("ã") || lower.contains("õ")) {
            scores.put("pt", scores.getOrDefault("pt", 0) + 4);
        }
        if (lower.contains("ł") || lower.contains("ą") || lower.contains("ę") || lower.contains("ż") || lower.contains("ś")) {
            scores.put("pl", scores.getOrDefault("pl", 0) + 4);
        }
        if (lower.contains("ř") || lower.contains("ě") || lower.contains("ů")) {
            scores.put("cs", scores.getOrDefault("cs", 0) + 4);
        }
        if (lower.contains("ș") || lower.contains("ț")) {
            scores.put("ro", scores.getOrDefault("ro", 0) + 4);
        }
        if (lower.contains("ğ") || lower.contains("ı") || lower.contains("ş")) {
            scores.put("tr", scores.getOrDefault("tr", 0) + 4);
        }
        if (lower.contains("ơ") || lower.contains("ư") || lower.contains("ạ") || lower.contains("ế")) {
            scores.put("vi", scores.getOrDefault("vi", 0) + 4);
        }
        if (lower.contains("å") || lower.contains("ø") || lower.contains("æ")) {
            scores.put("da", scores.getOrDefault("da", 0) + 2);
            scores.put("sv", scores.getOrDefault("sv", 0) + 2);
        }
        String best = null;
        int bestScore = 0;
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            if (entry.getValue() > bestScore) {
                bestScore = entry.getValue();
                best = entry.getKey();
            }
        }
        if (best != null && bestScore >= 2) {
            return best;
        }
        return "en";
    }
}
