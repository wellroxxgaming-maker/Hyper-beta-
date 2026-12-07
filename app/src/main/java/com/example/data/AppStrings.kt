package com.example.data

/**
 * Multi-language UI strings for iHome Apple / Hyper TV Launcher Beta.
 * Supports English (en-US), Malayalam (ml-IN), and Hindi (hi-IN).
 */
data class LocalizedUiStrings(
    val settings: String,
    val launcherSettings: String,
    val moduleCards: String,
    val editDock: String,
    val reorderApps: String,
    val partyMode: String,
    val search: String,
    val wifi: String,
    val aiAssistant: String,
    val wallpapers: String,
    val buttonMapper: String,
    val columns: String,
    val dockOpacity: String,
    val clockFormat: String,
    val language: String,
    val back: String,
    val letsGo: String,
    val skip: String,
    val unlockBeta: String,
    val enterPasswordHint: String,
    val chooseLanguagePrompt: String,
    val chooseProfilePrompt: String,
    val voiceListening: String,
    val policeSignal: String,
    val musicRgbSignal: String
)

object AppStrings {
    fun forLocale(locale: VoiceLocaleOption): LocalizedUiStrings = when (locale) {
        VoiceLocaleOption.MALAYALAM -> LocalizedUiStrings(
            settings = "സെറ്റിംഗ്സ്",
            launcherSettings = "ലോഞ്ചർ സെറ്റിംഗ്സ്",
            moduleCards = "മോഡ്യൂൾ കാർഡ്സ്",
            editDock = "ഡോക്ക് എഡിറ്റ്",
            reorderApps = "ആപ്പുകൾ ക്രമീകരിക്കുക",
            partyMode = "പാർട്ടി മോഡ്",
            search = "സെർച്ച്",
            wifi = "വൈ-ഫൈ",
            aiAssistant = "എഐ അസിസ്റ്റന്റ്",
            wallpapers = "വാൾപേപ്പറുകൾ",
            buttonMapper = "ബട്ടൺ മാപ്പർ",
            columns = "കോളങ്ങൾ",
            dockOpacity = "ഡോക്ക് ഒപ്പാസിറ്റി",
            clockFormat = "ക്ലോക്ക് ഫോർമാറ്റ്",
            language = "ഭാഷ (Language)",
            back = "തിരികെ",
            letsGo = "Let's Go",
            skip = "ഒഴിവാക്കുക",
            unlockBeta = "ബീറ്റാ ലോഞ്ചർ അൺലോക്ക്",
            enterPasswordHint = "ഓണർ പാസ്‌വേഡ് നൽകുക",
            chooseLanguagePrompt = "നിങ്ങളുടെ ഭാഷ തിരഞ്ഞെടുക്കുക: മലയാളം, English, അല്ലെങ്കിൽ हिन्दी",
            chooseProfilePrompt = "നിങ്ങൾ ഏത് മോഡ് ആണ് ഉപയോഗിക്കുന്നത്? Blind, Party / DJ, Normal, അല്ലെങ്കിൽ Grandparents?",
            voiceListening = "കേൾക്കുന്നു (മലയാളം)…",
            policeSignal = "പോലീസ് സിഗ്നൽ (Red & Blue)",
            musicRgbSignal = "മ്യൂസിക് RGB സിഗ്നൽ"
        )

        VoiceLocaleOption.HINDI -> LocalizedUiStrings(
            settings = "सेटिंग्स",
            launcherSettings = "लॉन्चर सेटिंग्स",
            moduleCards = "मॉड्यूल कार्ड्स",
            editDock = "डॉक एडिट",
            reorderApps = "ऐप्स क्रम बदलें",
            partyMode = "पार्टी मोड",
            search = "सर्च",
            wifi = "वाई-फाई",
            aiAssistant = "एआई असिस्टेंट",
            wallpapers = "वॉलपेपर",
            buttonMapper = "बटन मैपर",
            columns = "कॉलम",
            dockOpacity = "डॉक ओपैसिटी",
            clockFormat = "घड़ी फॉर्मेट",
            language = "भाषा (Language)",
            back = "वापस",
            letsGo = "Let's Go",
            skip = "छोड़ें",
            unlockBeta = "बीटा लॉन्चर अनलॉक",
            enterPasswordHint = "ओनर पासवर्ड दर्ज करें",
            chooseLanguagePrompt = "कृपया अपनी भाषा चुनें: हिन्दी, മലയാളം, या English",
            chooseProfilePrompt = "आप कौन सा मोड चुनना चाहते हैं? Blind, Party / DJ, Normal, या Grandparents?",
            voiceListening = "सुन रहा हूँ (हिन्दी)…",
            policeSignal = "पुलिस सिग्नल (Red & Blue)",
            musicRgbSignal = "म्यूजिक RGB सिग्नल"
        )

        VoiceLocaleOption.ENGLISH -> LocalizedUiStrings(
            settings = "Settings",
            launcherSettings = "Launcher settings",
            moduleCards = "Module cards",
            editDock = "Edit dock",
            reorderApps = "Reorder apps",
            partyMode = "Party Mode",
            search = "Search",
            wifi = "Wi-Fi",
            aiAssistant = "AI Assistant",
            wallpapers = "Wallpapers",
            buttonMapper = "Button Mapper",
            columns = "Columns",
            dockOpacity = "Dock opacity",
            clockFormat = "Clock format",
            language = "Language",
            back = "Back",
            letsGo = "Let's Go",
            skip = "Skip",
            unlockBeta = "Unlock Beta Launcher",
            enterPasswordHint = "Enter Owner Password",
            chooseLanguagePrompt = "Welcome to iHome Apple. Please choose your language: English, Malayalam, or Hindi.",
            chooseProfilePrompt = "Are you using Blind mode, Party DJ mode, Normal mode, or Grandparents mode?",
            voiceListening = "Listening (English)…",
            policeSignal = "Police Signal (Red & Blue)",
            musicRgbSignal = "Music RGB Signal"
        )
    }
}
