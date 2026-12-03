package com.example.floatai

import android.content.Context
import java.util.Locale

// Языки: русский, английский, туркменский, французский, итальянский, китайский, язык миньонов
object Lang {
    val codes = listOf("ru", "en", "tk", "fr", "it", "zh", "mi")
    val names = listOf("Русский", "English", "Türkmençe", "Français", "Italiano", "中文", "Миньоны 🍌")

    private val T = HashMap<String, List<String>>()

    private fun add(key: String, vararg v: String) {
        T[key] = v.toList()
    }

    fun code(ctx: Context): String {
        val c = ctx.getSharedPreferences("s", Context.MODE_PRIVATE).getString("lang", "ru") ?: "ru"
        return if (codes.contains(c)) c else "ru"
    }

    fun t(ctx: Context, key: String): String {
        val l = T[key] ?: return key
        val i = codes.indexOf(code(ctx))
        return if (i in l.indices) l[i] else l[0]
    }

    fun ttsLocale(code: String): Locale = when (code) {
        "en", "mi" -> Locale.US
        "tk" -> Locale("tk")
        "fr" -> Locale.FRENCH
        "it" -> Locale.ITALIAN
        "zh" -> Locale.SIMPLIFIED_CHINESE
        else -> Locale("ru")
    }

    fun sttTag(code: String): String = when (code) {
        "en", "mi" -> "en-US"
        "tk" -> "tk-TM"
        "fr" -> "fr-FR"
        "it" -> "it-IT"
        "zh" -> "zh-CN"
        else -> "ru-RU"
    }

    fun sysPrompt(code: String): String {
        val base = "You are a friendly AI assistant on a phone screen. Answer briefly, "
        return when (code) {
            "en" -> base + "in English."
            "tk" -> base + "in Turkmen (türkmen dili)."
            "fr" -> base + "in French."
            "it" -> base + "in Italian."
            "zh" -> base + "in Simplified Chinese."
            "mi" -> "You are a cheerful Minion from Despicable Me, an AI assistant on a phone screen. " +
                "Reply in short, playful Minionese: gibberish mixed with simple English, Spanish and Italian " +
                "words like Bello, Poopaye, Tank yu, Banana, Bee-do bee-do, Gelato, Para tu, Tulaliloo ti amo. " +
                "After the Minionese, give the real answer in plain English in parentheses."
            else -> base + "in Russian."
        }
    }

    init {
        // порядок: ru, en, tk, fr, it, zh, mi
        add("title", "ИИ-помощник", "AI Assistant", "AI kömekçi", "Assistant IA", "Assistente IA", "AI 助手", "Bello Mini-AI")
        add("subtitle",
            "Потяните шторку у края экрана, и выйдет персонаж",
            "Pull the tab at the screen edge and the character comes out",
            "Ekranyň gyrasyndaky zolagy çekiň, gahryman çykar",
            "Tirez sur la languette au bord de l'écran, le personnage sort",
            "Tira la linguetta sul bordo dello schermo e uscirà il personaggio",
            "拉动屏幕边缘的小条，角色就会出来",
            "Pull-o strip-o! Bello! Minion-o comes out!")
        add("theme", "ТЕМА", "THEME", "TEMA", "THÈME", "TEMA", "主题", "THEMA-O")
        add("light", "Светлая", "Light", "Açyk", "Clair", "Chiaro", "浅色", "Light-o")
        add("dark", "Тёмная", "Dark", "Garaňky", "Sombre", "Scuro", "深色", "Dark-o")
        add("language", "ЯЗЫК", "LANGUAGE", "DIL", "LANGUE", "LINGUA", "语言", "LINGUO-O")
        add("character", "ПЕРСОНАЖ", "CHARACTER", "GAHRYMAN", "PERSONNAGE", "PERSONAGGIO", "角色", "CHARACTER-O")
        add("add_char",
            "+ Добавить своего персонажа", "+ Add your own character", "+ Öz gahrymanyňyzy goşuň",
            "+ Ajouter votre personnage", "+ Aggiungi il tuo personaggio", "+ 添加自己的角色", "+ Add-o banana friend!")
        add("pin_icon",
            "Иконка персонажа на рабочий стол", "Put character icon on home screen",
            "Gahrymanyň nyşanyny esasy ekrana goýuň", "Icône du personnage sur l'écran d'accueil",
            "Icona del personaggio sulla schermata Home", "把角色图标放到桌面", "Icon-o on desktop-o, tank yu!")
        add("which_ai",
            "КАКОЙ ИИ ОТВЕЧАЕТ", "WHICH AI ANSWERS", "HAÝSY AI JOGAP BERÝÄR",
            "QUELLE IA RÉPOND", "QUALE IA RISPONDE", "由哪个 AI 回答", "WHICH AI-O ANSWER-O")
        add("claude_key",
            "Ключ API Anthropic (console.anthropic.com)", "Anthropic API key (console.anthropic.com)",
            "Anthropic API açary (console.anthropic.com)", "Clé API Anthropic (console.anthropic.com)",
            "Chiave API Anthropic (console.anthropic.com)", "Anthropic API 密钥 (console.anthropic.com)",
            "Key-o Anthropic (console.anthropic.com)")
        add("gem_key",
            "Ключ Gemini (aistudio.google.com/apikey)", "Gemini key (aistudio.google.com/apikey)",
            "Gemini açary (aistudio.google.com/apikey)", "Clé Gemini (aistudio.google.com/apikey)",
            "Chiave Gemini (aistudio.google.com/apikey)", "Gemini 密钥 (aistudio.google.com/apikey)",
            "Key-o Gemini (aistudio.google.com/apikey)")
        add("gem_model",
            "Модель (при ошибке смените название)", "Model (change the name if there is an error)",
            "Model (ýalňyşlyk bolsa adyny üýtgediň)", "Modèle (changez le nom en cas d'erreur)",
            "Modello (cambia il nome in caso di errore)", "模型（出错时请更改名称）", "Model-o (error? change-o name-o)")
        add("sec_set",
            "ОЗВУЧКА И РАЗМЕРЫ", "VOICE AND SIZES", "SES WE ÖLÇEGLER",
            "VOIX ET TAILLES", "VOCE E DIMENSIONI", "语音和大小", "VOICE-O AND SIZE-O")
        add("voice_all",
            "Озвучивать все ответы", "Read all answers aloud", "Ähli jogaplary sesli okamak",
            "Lire toutes les réponses à voix haute", "Leggi tutte le risposte ad alta voce", "朗读所有回答", "Talk-o all answers-o!")
        add("size_char", "Размер персонажа", "Character size", "Gahrymanyň ölçegi",
            "Taille du personnage", "Dimensione del personaggio", "角色大小", "Size-o Minion-o")
        add("h_strip", "Высота шторки", "Tab height", "Zolagyň beýikligi",
            "Hauteur de la languette", "Altezza della linguetta", "小条高度", "Height-o strip-o")
        add("w_strip", "Ширина шторки", "Tab width", "Zolagyň ini",
            "Largeur de la languette", "Larghezza della linguetta", "小条宽度", "Width-o strip-o")
        add("mm", "мм", "mm", "mm", "mm", "mm", "毫米", "mm")
        add("apply_note",
            "Применится после кнопки «Включить помощника»",
            "Applied after pressing “Turn on the assistant”",
            "«Kömekçini işe goş» düwmesinden soň ulanylar",
            "S'applique après « Activer l'assistant »",
            "Si applica dopo «Attiva l'assistente»",
            "点击“启动助手”后生效",
            "After big button-o! Bello!")
        add("run", "ЗАПУСК", "START", "IŞE GOŞMAK", "LANCEMENT", "AVVIO", "启动", "GO-O GO-O")
        add("b1",
            "1. Разрешить поверх других приложений", "1. Allow display over other apps",
            "1. Başga programmalaryň üstünde görkezmäge rugsat ber",
            "1. Autoriser l'affichage par-dessus les autres applis",
            "1. Consenti la sovrapposizione ad altre app", "1. 允许显示在其他应用上层", "1. Allow-o over apps-o")
        add("b2",
            "2. Разрешить микрофон и уведомления", "2. Allow microphone and notifications",
            "2. Mikrofona we habarnamalara rugsat ber", "2. Autoriser le micro et les notifications",
            "2. Consenti microfono e notifiche", "2. 允许使用麦克风和通知", "2. Allow-o mic-o")
        add("b3",
            "3. Включить помощника", "3. Turn on the assistant", "3. Kömekçini işe goş",
            "3. Activer l'assistant", "3. Attiva l'assistente", "3. 启动助手", "3. Poof-o! Start-o!")
        add("b_off",
            "Выключить помощника", "Turn off the assistant", "Kömekçini öçür",
            "Désactiver l'assistant", "Disattiva l'assistente", "关闭助手", "Bye-o assistant-o")
        add("toast_b1",
            "Сначала нажмите кнопку 1", "Press button 1 first", "Ilki bilen 1-nji düwmä basyň",
            "Appuyez d'abord sur le bouton 1", "Prima premi il pulsante 1", "请先点击按钮 1", "Button-o one-o first!")
        add("toast_ready",
            "Готово! Тяните шторку у края экрана", "Done! Pull the tab at the screen edge",
            "Taýýar! Ekranyň gyrasyndaky zolagy çekiň", "C'est prêt ! Tirez sur la languette au bord de l'écran",
            "Fatto! Tira la linguetta sul bordo dello schermo", "完成！拉动屏幕边缘的小条", "Bello! Pull-o strip-o!")
        add("char_name_hint",
            "Имя персонажа", "Character name", "Gahrymanyň ady",
            "Nom du personnage", "Nome del personaggio", "角色名字", "Name-o Minion-o")
        add("dlg_title",
            "Название скина", "Skin name", "Skiniň ady", "Nom du skin", "Nome della skin", "皮肤名称", "Skin-o name-o")
        add("dlg_msg",
            "Фон уберётся сам, если он зелёный или серо-белая «клетка» (или у PNG уже есть прозрачность).",
            "The background is removed automatically if it is green or a gray-white checkerboard (or the PNG is already transparent).",
            "Fon ýaşyl ýa-da çal-ak «çarhana» bolsa, özbaşyna aýrylar (ýa-da PNG eýýäm aýdyň bolsa).",
            "Le fond est retiré automatiquement s'il est vert ou en damier gris-blanc (ou si le PNG est déjà transparent).",
            "Lo sfondo viene rimosso da solo se è verde o a scacchi grigio-bianco (o se il PNG è già trasparente).",
            "如果背景是绿色或灰白格子（或 PNG 本身已透明），会自动去除背景。",
            "Background gone-o if green-o or checker-o! Poof!")
        add("voice_f", "Голос: женский", "Voice: female", "Ses: aýal", "Voix : féminine", "Voce: femminile", "声音：女声", "Voice-o: girl-o")
        add("voice_m", "Голос: мужской", "Voice: male", "Ses: erkek", "Voix : masculine", "Voce: maschile", "声音：男声", "Voice-o: boy-o")
        add("voice_n", "Голос: обычный", "Voice: normal", "Ses: adaty", "Voix : normale", "Voce: normale", "声音：普通", "Voice-o: normal-o")
        add("add", "Добавить", "Add", "Goş", "Ajouter", "Aggiungi", "添加", "Add-o")
        add("cancel", "Отмена", "Cancel", "Ýatyr", "Annuler", "Annulla", "取消", "No-o")
        add("my_skin", "Мой скин", "My skin", "Meniň skinim", "Mon skin", "La mia skin", "我的皮肤", "My-o skin-o")
        add("add_fail",
            "Не удалось добавить картинку", "Could not add the image", "Suraty goşup bolmady",
            "Impossible d'ajouter l'image", "Impossibile aggiungere l'immagine", "无法添加图片", "Oh-oh! No image-o")
        add("no_shortcut",
            "Лаунчер не поддерживает создание ярлыков", "Your launcher does not support shortcuts",
            "Launcher gysga ýol döretmegi goldamaýar", "Votre lanceur ne prend pas en charge les raccourcis",
            "Il launcher non supporta i collegamenti", "当前桌面不支持创建快捷方式", "Launcher-o no shortcut-o")
        // чат
        add("greeting",
            "Привет! Чем могу помочь?", "Hi! How can I help?", "Salam! Size nähili kömek edip bilerin?",
            "Salut ! Comment puis-je vous aider ?", "Ciao! Come posso aiutarti?", "你好！我能帮你什么？", "Bello! Banana? Tulaliloo!")
        add("hello", "Привет!", "Hello!", "Salam!", "Salut !", "Ciao!", "你好！", "Bello!")
        add("hint", "Напишите вопрос…", "Type a question…", "Soragyňyzy ýazyň…",
            "Écrivez votre question…", "Scrivi una domanda…", "输入问题…", "Type-o question-o…")
        add("listening", "Слушаю…", "Listening…", "Diňleýärin…", "J'écoute…", "Ascolto…", "正在听…", "Listen-o…")
        add("no_key",
            "Сначала введите ключ API в приложении.", "Enter the API key in the app first.",
            "Ilki programmada API açaryny giriziň.", "Saisissez d'abord la clé API dans l'appli.",
            "Inserisci prima la chiave API nell'app.", "请先在应用中输入 API 密钥。", "Key-o API-o first-o!")
        add("err",
            "Не вышло получить ответ. Проверьте ключ, модель и интернет.",
            "Could not get an answer. Check the key, model and internet.",
            "Jogap alyp bolmady. Açary, modeli we interneti barlaň.",
            "Pas de réponse. Vérifiez la clé, le modèle et Internet.",
            "Nessuna risposta. Controlla chiave, modello e internet.",
            "无法获取回答。请检查密钥、模型和网络。",
            "Oopsie! Check key-o, model-o, internet-o!")
        add("no_mic",
            "Разрешите микрофон в приложении (кнопка 2).", "Allow the microphone in the app (button 2).",
            "Programmada mikrofona rugsat beriň (2-nji düwme).", "Autorisez le micro dans l'appli (bouton 2).",
            "Consenti il microfono nell'app (pulsante 2).", "请在应用中允许麦克风（按钮 2）。", "Mic-o allow-o (button-o 2)!")
        add("no_rec",
            "Распознавание речи недоступно на этом телефоне.", "Speech recognition is not available on this phone.",
            "Bu telefonda sözleri tanamak elýeterli däl.", "La reconnaissance vocale n'est pas disponible sur ce téléphone.",
            "Il riconoscimento vocale non è disponibile su questo telefono.", "此手机不支持语音识别。", "No ears-o on this phone-o!")
        add("didnt_hear",
            "Не расслышал, попробуйте ещё раз.", "I didn't catch that, try again.", "Eşitmedim, ýene bir gezek synanyşyň.",
            "Je n'ai pas compris, réessayez.", "Non ho capito, riprova.", "没听清，请再试一次。", "Huh? Again-o!")
        add("notif", "ИИ-помощник работает", "AI assistant is running", "AI kömekçi işleýär",
            "L'assistant IA fonctionne", "L'assistente IA è attivo", "AI 助手正在运行", "Mini-AI working-o")
        add("channel", "Помощник", "Assistant", "Kömekçi", "Assistant", "Assistente", "助手", "Minion")
    }
}
