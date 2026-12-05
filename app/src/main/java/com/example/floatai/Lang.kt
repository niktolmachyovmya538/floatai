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

    fun sysPrompt(code: String): String = core(code) + " " + TOOLS_NOTE

    private const val TOOLS_NOTE =
        "You can control the user's Android phone with tools: find and open files, open apps and settings, " +
            "set alarms and timers, flashlight, volume, media keys, battery and storage info, web pages, maps, " +
            "the dialer, SMS drafts and calendar events. When the user asks for an action, call the matching tool " +
            "instead of only explaining. When the user asks where something is (a file, a setting, an app), do not just " +
            "describe it: lead them there. Open the file with open_file, the folder with show_in_folder, a settings page with " +
            "open_settings, an app with open_app or open_app_info, and say in one short sentence what you opened. " +
            "Calls, SMS and calendar events are opened as drafts that the user confirms. " +
            "You cannot delete files or send messages by yourself. If a tool returns NO_PERMISSION, tell the user to " +
            "press the files access button in the app settings. Never say an action is done unless the tool result " +
            "confirms it. Keep the final answer short."

    private fun core(code: String): String {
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

        // инструкция и файлы
        add("sec_guide", "ИНСТРУКЦИЯ", "GUIDE", "GÖRKEZME", "MODE D'EMPLOI", "ISTRUZIONI", "使用说明", "HOW-O TO-O")
        add("guide_title", "Инструкция", "How to use", "Ulanyş görkezmesi", "Mode d'emploi", "Istruzioni", "使用说明", "How-o to-o use-o")
        add("guide_btn", "Открыть инструкцию", "Open the guide", "Görkezmäni aç", "Ouvrir le mode d'emploi", "Apri le istruzioni", "打开使用说明", "Open-o guide-o")
        add("ok", "Понятно", "Got it", "Düşnükli", "Compris", "Ho capito", "知道了", "Bello!")
        add("b_files",
            "Доступ к файлам (для поиска файлов)", "Files access (to find files)",
            "Faýllara girmek (faýl gözlemek üçin)", "Accès aux fichiers (pour chercher des fichiers)",
            "Accesso ai file (per cercare i file)", "文件访问权限（用于查找文件）", "Files-o access-o")
        add("guide",
            "1. В разделе «Запуск» нажмите по порядку: 1 (поверх приложений), 2 (микрофон), «Доступ к файлам», затем 3 (включить).\n2. Вставьте ключ API (Claude или Gemini) в разделе «Какой ИИ отвечает».\n3. Потяните шторку у края экрана: выйдет персонаж и откроется чат.\n4. Напишите вопрос или нажмите 🎤 и скажите.\n5. Персонажа можно двигать. Тап — открыть или свернуть чат, долгое нажатие — убрать.\n\nЧто умеет помощник (просто попросите):\n• искать файлы: «где мой договор в PDF?», «последние фото», «что в папке Download», и открывать найденное\n• открывать приложения и настройки: «открой YouTube», «открой настройки Wi-Fi»\n• будильник и таймер, фонарик, громкость, пауза и следующий трек\n• заряд батареи, свободная память, дата и время\n• открывать сайты, искать в интернете, карты («найди кафе рядом»)\n• набирать номер или готовить SMS (отправляете вы сами), добавлять события в календарь\n\nСкины, язык и тему можно менять в настройках. Эта инструкция всегда доступна по кнопке в настройках.",
            "1. In the “Start” section press in order: 1 (over other apps), 2 (microphone), “Files access”, then 3 (turn on).\n2. Enter an API key (Claude or Gemini) in “Which AI answers”.\n3. Pull the tab at the screen edge: the character comes out and the chat opens.\n4. Type a question or tap 🎤 and speak.\n5. You can drag the character. Tap = open/hide the chat, long press = dismiss.\n\nWhat the assistant can do (just ask):\n• find files: “where is my PDF contract?”, “latest photos”, “what is in Downloads”, and open what it finds\n• open apps and settings: “open YouTube”, “open Wi-Fi settings”\n• alarm and timer, flashlight, volume, pause / next track\n• battery level, free storage, date and time\n• open websites, search the web, maps (“find a cafe nearby”)\n• dial a number or prepare an SMS (you press send), add calendar events\n\nSkins, language and theme are changed in settings. This guide is always available with the button in settings.",
            "1. «Işe goşmak» bölüminde yzygiderlikde basyň: 1 (başga programmalaryň üstünde), 2 (mikrofon), «Faýllara girmek», soň 3 (işe goş).\n2. «Haýsy AI jogap berýär» bölüminde API açaryny (Claude ýa-da Gemini) giriziň.\n3. Ekranyň gyrasyndaky zolagy çekiň: gahryman çykar we çat açylar.\n4. Soragyňyzy ýazyň ýa-da 🎤 basyp aýdyň.\n5. Gahrymany süýşürip bolýar. Bir gezek basmak - çaty açmak/ýapmak, uzak basmak - aýyrmak.\n\nKömekçi näme edip bilýär (diňe soraň):\n• faýl tapmak: «PDF şertnamam nirede?», «soňky suratlar», «Download-da näme bar», tapylan faýly açmak\n• programmalary we sazlamalary açmak: «YouTube-y aç», «Wi-Fi sazlamalaryny aç»\n• budilnik we taýmer, fonar, ses, saklamak / indiki aýdym\n• batareýanyň derejesi, boş ýer, sene we wagt\n• web sahypalaryny açmak, internetde gözlemek, kartalar («golaýdaky kafe tap»)\n• belgi terip bermek ýa-da SMS taýýarlamak (ibermegi özüňiz), senenama wakasyny goşmak\n\nSkinler, dil we tema sazlamalarda üýtgedilýär. Bu görkezme sazlamalardaky düwme bilen hemişe elýeterli.",
            "1. Dans « Lancement », appuyez dans l'ordre : 1 (par-dessus les autres applis), 2 (micro), « Accès aux fichiers », puis 3 (activer).\n2. Saisissez une clé API (Claude ou Gemini) dans « Quelle IA répond ».\n3. Tirez sur la languette au bord de l'écran : le personnage sort et le chat s'ouvre.\n4. Écrivez une question ou appuyez sur 🎤 et parlez.\n5. Vous pouvez déplacer le personnage. Toucher = ouvrir/réduire le chat, appui long = le retirer.\n\nCe que fait l'assistant (demandez simplement) :\n• chercher des fichiers : « où est mon contrat PDF ? », « dernières photos », « que contient Download », puis les ouvrir\n• ouvrir des applis et des réglages : « ouvre YouTube », « ouvre les réglages Wi-Fi »\n• alarme et minuteur, lampe torche, volume, pause / piste suivante\n• niveau de batterie, stockage libre, date et heure\n• ouvrir un site, chercher sur le web, cartes (« trouve un café près d'ici »)\n• composer un numéro ou préparer un SMS (vous l'envoyez vous-même), ajouter un événement au calendrier\n\nLes skins, la langue et le thème se changent dans les réglages. Ce mode d'emploi reste disponible avec le bouton des réglages.",
            "1. In «Avvio» premi in ordine: 1 (sopra altre app), 2 (microfono), «Accesso ai file», poi 3 (attiva).\n2. Inserisci una chiave API (Claude o Gemini) in «Quale IA risponde».\n3. Tira la linguetta sul bordo dello schermo: esce il personaggio e si apre la chat.\n4. Scrivi una domanda o tocca 🎤 e parla.\n5. Puoi spostare il personaggio. Tocco = apri/riduci la chat, pressione lunga = rimuovi.\n\nCosa sa fare l'assistente (chiedi e basta):\n• cercare file: «dov'è il mio contratto PDF?», «ultime foto», «cosa c'è in Download», e aprirli\n• aprire app e impostazioni: «apri YouTube», «apri le impostazioni Wi-Fi»\n• sveglia e timer, torcia, volume, pausa / brano successivo\n• livello batteria, memoria libera, data e ora\n• aprire siti, cercare sul web, mappe («trova un bar qui vicino»)\n• comporre un numero o preparare un SMS (lo invii tu), aggiungere eventi al calendario\n\nSkin, lingua e tema si cambiano nelle impostazioni. Queste istruzioni sono sempre disponibili con il pulsante nelle impostazioni.",
            "1. 在“启动”部分按顺序点击：1（显示在其他应用上层）、2（麦克风）、“文件访问权限”，最后点 3（启动）。\n2. 在“由哪个 AI 回答”中填入 API 密钥（Claude 或 Gemini）。\n3. 拉动屏幕边缘的小条：角色出现并打开聊天。\n4. 输入问题，或点 🎤 说话。\n5. 角色可以拖动。轻点 = 打开/收起聊天，长按 = 收起角色。\n\n助手能做什么（直接说就行）：\n• 查找文件：“我的 PDF 合同在哪？”“最近的照片”“下载文件夹里有什么”，并可打开找到的文件\n• 打开应用和设置：“打开 YouTube”“打开 Wi-Fi 设置”\n• 闹钟和计时器、手电筒、音量、暂停/下一首\n• 电量、剩余存储空间、日期和时间\n• 打开网站、网络搜索、地图（“找附近的咖啡馆”）\n• 拨号或准备短信（由你自己发送）、添加日历事件\n\n皮肤、语言和主题可在设置中更改。设置里的按钮可随时再次打开本说明。",
            "Bello! 🍌\n1. In “GO-O GO-O”: press-o 1, 2, “Files-o access-o”, then 3. Poof!\n2. Put-o key-o (Claude or Gemini) in the AI part-o.\n3. Pull-o strip-o at screen edge: Minion-o comes out! Banana!\n4. Type-o or tap 🎤 and talk-o: “Bababa!”\n5. Drag-o Minion-o anywhere. Tap = chat open/close, long press = Poopaye!\n\nMinion can do-o (just ask-o):\n• find-o files-o: “where-o my PDF?”, “last photos-o”, open-o them\n• open-o apps-o and settings-o\n• alarm-o, timer-o, flashlight-o, volume-o, music-o\n• battery-o, storage-o, date-o and time-o\n• websites-o, search-o, maps-o\n• dial-o number-o, SMS-o draft-o, calendar-o\n\nSkins-o, language-o and theme-o in settings-o. This guide-o always there-o. Tank yu! Tulaliloo!")

        // правила и конфиденциальность
        add("terms_title", "Правила и конфиденциальность", "Rules and privacy", "Düzgünler we gizlinlik",
            "Règles et confidentialité", "Regole e privacy", "规则与隐私", "Rules-o and privacy-o")
        add("accept", "Принимаю", "Accept", "Kabul edýärin", "J'accepte", "Accetto", "同意", "Accept-o!")
        add("decline", "Не принимаю", "Decline", "Kabul etmeýärin", "Je refuse", "Non accetto", "不同意", "No-o")
        add("sec_terms", "ПРАВИЛА", "RULES", "DÜZGÜNLER", "RÈGLES", "REGOLE", "规则", "RULES-O")
        add("terms_btn", "Конфиденциальность и правила", "Privacy and rules", "Gizlinlik we düzgünler",
            "Confidentialité et règles", "Privacy e regole", "隐私与规则", "Privacy-o and rules-o")
        add("terms",
            "Это личный проект, а не коммерческий сервис. Перед использованием прочитайте:\n\n1. Что отправляется. Ваши сообщения и результаты действий помощника (например, названия и пути найденных файлов) отправляются выбранному ИИ-сервису, Claude (Anthropic) или Gemini (Google), по вашему собственному ключу API. На эти данные действуют их условия и политика конфиденциальности. Не пишите пароли, номера карт и другие секретные данные.\n2. Что остаётся на телефоне. Ключ API, настройки и добавленные вами картинки хранятся только на вашем устройстве. У автора приложения нет серверов, рекламы и аналитики, он не видит ваших данных.\n3. Разрешения. «Поверх других приложений» нужно, чтобы показывать персонажа и чат. Микрофон нужен для голосового ввода (речь распознаёт служба вашего телефона, обычно Google). «Доступ к файлам» используется только для поиска и открытия файлов по вашей просьбе. Файлы не загружаются, но названия и пути найденных файлов попадают в диалог с ИИ.\n4. Действия на телефоне. Помощник может открывать приложения и настройки, ставить будильник и другое. Звонки, SMS и события календаря открываются как черновик, подтверждаете их вы. Удалять файлы и отправлять сообщения он не может.\n5. Ответы ИИ могут быть неверными. Проверяйте важное. Вы сами отвечаете за использование приложения и за расходы по своему ключу API.\n6. Картинки и персонажи. Встроенные и добавленные изображения могут быть защищены авторским правом. Добавляйте только то, что вы вправе использовать, и не распространяйте чужие изображения.\n7. Приложение предоставляется «как есть», без гарантий.\n\nНажимая «Принимаю», вы подтверждаете, что прочитали это и согласны.",
            "This is a personal project, not a commercial service. Please read before use:\n\n1. What is sent. Your messages and the results of the assistant's actions (for example names and paths of found files) are sent to the AI service you choose, Claude (Anthropic) or Gemini (Google), using your own API key. Their terms and privacy policies apply to that data. Do not type passwords, card numbers or other secrets.\n2. What stays on the phone. The API key, settings and images you add are stored only on your device. The app's author has no servers, ads or analytics and does not see your data.\n3. Permissions. “Display over other apps” shows the character and chat. The microphone is for voice input (speech recognition is done by your phone's service, usually Google). “Files access” is used only to find and open files when you ask. Files are not uploaded, but names and paths of found files become part of the conversation with the AI.\n4. Actions on the phone. The assistant can open apps and settings, set alarms and more. Calls, SMS and calendar events open as drafts that you confirm. It cannot delete files or send messages.\n5. AI answers can be wrong. Check important things. You are responsible for how you use the app and for the costs of your API key.\n6. Images and characters. Built-in and added images may be protected by copyright. Add only what you have the right to use and do not redistribute other people's images.\n7. The app is provided “as is”, without warranty.\n\nBy tapping “Accept” you confirm that you have read and agree.",
            "Bu şahsy taslama, täjirçilik hyzmaty däl. Ulanmazdan öň okaň:\n\n1. Näme iberilýär. Habarlaryňyz we kömekçiniň hereketleriniň netijeleri (mysal üçin, tapylan faýllaryň atlary we ýollary) saýlan AI hyzmatyňyza, Claude (Anthropic) ýa-da Gemini (Google), öz API açaryňyz bilen iberilýär. Bu maglumatlara olaryň düzgünleri we gizlinlik syýasaty degişlidir. Parol, kartoçka belgilerini ýa-da beýleki gizlin maglumatlary ýazmaň.\n2. Telefonda näme saklanýar. API açary, sazlamalar we goşan suratlaryňyz diňe öz enjamyňyzda saklanýar. Programmanyň awtorynyň serwerleri, mahabaty we analitikasy ýok, ol maglumatlaryňyzy görmeýär.\n3. Rugsatlar. «Başga programmalaryň üstünde» gahrymany we çaty görkezmek üçin. Mikrofon ses bilen girizmek üçin (sözleri tanamagy telefonyňyzyň hyzmaty, adatça Google ýerine ýetirýär). «Faýllara girmek» diňe siz soranyňyzda faýl tapmak we açmak üçin ulanylýar. Faýllar ýüklenmeýär, ýöne tapylan faýllaryň atlary we ýollary AI bilen gepleşigiň bir bölegi bolýar.\n4. Telefondaky hereketler. Kömekçi programmalary we sazlamalary açyp, budilnik gurup bilýär. Jaňlar, SMS we senenama wakalary taslama hökmünde açylýar, tassyklamagy özüňiz edýärsiňiz. Faýllary pozup ýa-da habar iberip bilmeýär.\n5. AI jogaplary ýalňyş bolup biler. Möhüm zatlary barlaň. Programmany ulanyşyňyz we API açaryňyzyň çykdajylary üçin özüňiz jogap berýärsiňiz.\n6. Suratlar we gahrymanlar. Ýerleşdirilen we goşan suratlaryňyz awtorlyk hukugy bilen goralyp bilner. Diňe ulanmaga haky bolan zatlaryňyzy goşuň, başgalaryň suratlaryny ýaýratmaň.\n7. Programma «bar bolşy ýaly», kepillik bolmazdan berilýär.\n\n«Kabul edýärin» düwmesine basmak bilen okandygyňyzy we razydygyňyzy tassyklaýarsyňyz.",
            "Ceci est un projet personnel, pas un service commercial. À lire avant utilisation :\n\n1. Ce qui est envoyé. Vos messages et les résultats des actions de l'assistant (par exemple noms et chemins de fichiers trouvés) sont envoyés au service d'IA que vous choisissez, Claude (Anthropic) ou Gemini (Google), avec votre propre clé API. Leurs conditions et politiques de confidentialité s'appliquent. N'écrivez pas de mots de passe, de numéros de carte ni d'autres secrets.\n2. Ce qui reste sur le téléphone. La clé API, les réglages et les images ajoutées sont stockés uniquement sur votre appareil. L'auteur n'a ni serveurs, ni publicité, ni statistiques et ne voit pas vos données.\n3. Autorisations. « Afficher par-dessus les autres applis » sert à montrer le personnage et le chat. Le micro sert à la saisie vocale (la reconnaissance est faite par le service de votre téléphone, souvent Google). « Accès aux fichiers » sert uniquement à chercher et ouvrir des fichiers à votre demande. Les fichiers ne sont pas envoyés, mais les noms et chemins trouvés font partie de la conversation avec l'IA.\n4. Actions sur le téléphone. L'assistant peut ouvrir des applis et des réglages, programmer des alarmes, etc. Appels, SMS et événements s'ouvrent comme brouillons que vous confirmez. Il ne peut ni supprimer de fichiers ni envoyer de messages.\n5. Les réponses de l'IA peuvent être fausses. Vérifiez l'important. Vous êtes responsable de votre usage et des coûts de votre clé API.\n6. Images et personnages. Les images intégrées ou ajoutées peuvent être protégées par le droit d'auteur. N'ajoutez que ce que vous avez le droit d'utiliser et ne diffusez pas les images d'autrui.\n7. L'application est fournie « telle quelle », sans garantie.\n\nEn appuyant sur « J'accepte », vous confirmez avoir lu et accepté.",
            "Questo è un progetto personale, non un servizio commerciale. Da leggere prima dell'uso:\n\n1. Cosa viene inviato. I tuoi messaggi e i risultati delle azioni dell'assistente (ad esempio nomi e percorsi dei file trovati) vengono inviati al servizio IA che scegli, Claude (Anthropic) o Gemini (Google), con la tua chiave API. Si applicano i loro termini e le loro informative sulla privacy. Non scrivere password, numeri di carta o altri segreti.\n2. Cosa resta sul telefono. Chiave API, impostazioni e immagini aggiunte sono salvate solo sul tuo dispositivo. L'autore non ha server, pubblicità o statistiche e non vede i tuoi dati.\n3. Permessi. «Sopra altre app» serve a mostrare personaggio e chat. Il microfono serve per l'input vocale (il riconoscimento è fatto dal servizio del telefono, di solito Google). «Accesso ai file» serve solo a cercare e aprire file quando lo chiedi. I file non vengono caricati, ma nomi e percorsi dei file trovati entrano nella conversazione con l'IA.\n4. Azioni sul telefono. L'assistente può aprire app e impostazioni, impostare sveglie e altro. Chiamate, SMS ed eventi si aprono come bozze che confermi tu. Non può eliminare file né inviare messaggi.\n5. Le risposte dell'IA possono essere sbagliate. Controlla le cose importanti. Sei responsabile dell'uso e dei costi della tua chiave API.\n6. Immagini e personaggi. Le immagini incluse o aggiunte possono essere protette dal diritto d'autore. Aggiungi solo ciò che hai il diritto di usare e non diffondere immagini altrui.\n7. L'app è fornita «così com'è», senza garanzie.\n\nToccando «Accetto» confermi di aver letto e di essere d'accordo.",
            "这是个人项目，不是商业服务。使用前请阅读：\n\n1. 会发送什么。你的消息以及助手操作的结果（例如找到的文件名和路径）会通过你自己的 API 密钥发送给你选择的 AI 服务：Claude（Anthropic）或 Gemini（Google）。这些数据适用其服务条款和隐私政策。请勿输入密码、银行卡号等机密信息。\n2. 手机上保存什么。API 密钥、设置和你添加的图片只保存在你的设备上。作者没有服务器、广告或统计，也看不到你的数据。\n3. 权限。“显示在其他应用上层”用于显示角色和聊天。麦克风用于语音输入（语音识别由手机的服务完成，通常是 Google）。“文件访问权限”仅在你要求时用于查找和打开文件。文件不会被上传，但找到的文件名和路径会成为与 AI 对话的一部分。\n4. 手机上的操作。助手可以打开应用和设置、设置闹钟等。拨号、短信和日历事件只会以草稿形式打开，由你确认。它不能删除文件或发送消息。\n5. AI 的回答可能有误，重要内容请自行核实。你需自行承担使用本应用的责任以及 API 密钥产生的费用。\n6. 图片和角色。内置或你添加的图片可能受版权保护。请只添加你有权使用的内容，不要传播他人的图片。\n7. 本应用按“现状”提供，不提供任何保证。\n\n点击“同意”即表示你已阅读并同意以上内容。",
            "Bello! 🍌 Short rules-o:\n\n1. Your messages-o (and file names-o the Minion finds-o) go-o to Claude or Gemini with YOUR key-o. Their rules-o apply-o. No passwords-o, no card numbers-o!\n2. Key-o, settings-o and your pictures-o stay-o on your phone-o. No servers-o, no ads-o, no spying-o.\n3. Permissions-o: over apps-o (to show Minion-o), mic-o (voice-o), files-o (only when you ask-o).\n4. Minion opens apps-o, alarms-o, drafts-o for calls-o and SMS-o. You press-o the button-o. Minion no delete-o files-o!\n5. AI can be wrong-o. Check-o important things-o. Costs-o of your key-o are yours-o.\n6. Pictures-o can have copyright-o. Add-o only what you may use-o.\n7. App is “as is-o”, no warranty-o.\n\nTap “Accept” = you read-o and agree-o. Tank yu!")

        // редактор персонажа и Shimeji
        add("add_title",
            "Добавить персонажа",
            "Add a character",
            "Gahryman goş",
            "Ajouter un personnage",
            "Aggiungi un personaggio",
            "添加角色",
            "Add-o Minion-o")
        add("from_gallery",
            "Из галереи",
            "From gallery",
            "Galereýadan",
            "Depuis la galerie",
            "Dalla galleria",
            "从相册选择",
            "From gallery-o")
        add("draw_self",
            "Нарисовать самому",
            "Draw it myself",
            "Özüm çyzaryn",
            "Le dessiner moi-même",
            "Disegnalo tu",
            "自己绘制",
            "Draw-o myself-o")
        add("ed_crop_title",
            "Вырезка персонажа",
            "Cut out the character",
            "Gahrymany kesmek",
            "Détourer le personnage",
            "Ritaglia il personaggio",
            "抠出角色",
            "Cut-o Minion-o")
        add("ed_draw_title",
            "Рисунок персонажа",
            "Draw the character",
            "Gahrymany çyzmak",
            "Dessiner le personnage",
            "Disegna il personaggio",
            "绘制角色",
            "Draw-o Minion-o")
        add("ed_hint_crop",
            "Зелёным отметьте, что оставить, красным — что убрать, потом «Применить ИИ». Двумя пальцами: приблизить и двигать. Кисть от 1 пикселя.",
            "Mark what to keep in green and what to remove in red, then tap “Apply AI”. Two fingers: zoom and move. Brush from 1 pixel.",
            "Saklanjak ýerleri ýaşyl, aýrylajak ýerleri gyzyl bilen belläň, soň «AI ulan» basyň. Iki barmak bilen: ýakynlaşdyr we süýşür. Çotga 1 pikselden.",
            "Marquez en vert ce qu'il faut garder, en rouge ce qu'il faut retirer, puis « Appliquer l'IA ». Deux doigts : zoom et déplacement. Pinceau dès 1 pixel.",
            "Segna in verde cosa tenere e in rosso cosa togliere, poi «Applica IA». Due dita: zoom e spostamento. Pennello da 1 pixel.",
            "用绿色标出要保留的部分，红色标出要去掉的部分，然后点“应用 AI”。双指缩放和移动。画笔最小 1 像素。",
            "Green-o keep-o, red-o remove-o, then Apply-o AI-o! Two fingers-o zoom-o. Brush 1 pixel-o!")
        add("ed_hint_draw",
            "Рисуйте пальцем. Двумя пальцами: приблизить и двигать. Кисть от 1 пикселя.",
            "Draw with your finger. Two fingers: zoom and move. Brush from 1 pixel.",
            "Barmagyňyz bilen çyzyň. Iki barmak bilen: ýakynlaşdyr we süýşür. Çotga 1 pikselden.",
            "Dessinez au doigt. Deux doigts : zoom et déplacement. Pinceau dès 1 pixel.",
            "Disegna col dito. Due dita: zoom e spostamento. Pennello da 1 pixel.",
            "用手指绘制。双指缩放和移动。画笔最小 1 像素。",
            "Draw-o with finger-o! Brush 1 pixel-o!")
        add("t_keep",
            "ИИ: оставить",
            "AI: keep",
            "AI: saklamak",
            "IA : garder",
            "IA: tieni",
            "AI：保留",
            "AI-o: keep-o")
        add("t_remove",
            "ИИ: убрать",
            "AI: remove",
            "AI: aýyrmak",
            "IA : retirer",
            "IA: togli",
            "AI：去掉",
            "AI-o: remove-o")
        add("t_apply",
            "Применить ИИ",
            "Apply AI",
            "AI ulan",
            "Appliquer l'IA",
            "Applica IA",
            "应用 AI",
            "Apply-o AI-o")
        add("t_erase",
            "Стереть",
            "Erase",
            "Öçür",
            "Gomme",
            "Cancella",
            "擦除",
            "Erase-o")
        add("t_restore",
            "Вернуть",
            "Restore",
            "Dikelt",
            "Restaurer",
            "Ripristina",
            "恢复",
            "Back-o")
        add("t_auto",
            "Авто (зелёный/клетка)",
            "Auto (green/checker)",
            "Awto (ýaşyl/çarhana)",
            "Auto (vert/damier)",
            "Auto (verde/scacchi)",
            "自动（绿色/格子）",
            "Auto-o")
        add("t_smooth",
            "Сгладить",
            "Smooth",
            "Ýumşat",
            "Lisser",
            "Sfuma",
            "平滑",
            "Smooth-o")
        add("t_clear",
            "Убрать метки",
            "Clear marks",
            "Belgileri arassala",
            "Effacer les marques",
            "Cancella segni",
            "清除标记",
            "Clear-o marks-o")
        add("t_hand",
            "Рука",
            "Hand",
            "El",
            "Main",
            "Mano",
            "移动",
            "Hand-o")
        add("t_brush",
            "Кисть",
            "Brush",
            "Çotga",
            "Pinceau",
            "Pennello",
            "画笔",
            "Brush-o")
        add("t_fill",
            "Заливка",
            "Fill",
            "Doldur",
            "Remplir",
            "Riempi",
            "填充",
            "Fill-o")
        add("t_pick",
            "Пипетка",
            "Picker",
            "Reňk al",
            "Pipette",
            "Contagocce",
            "取色",
            "Pick-o")
        add("t_color",
            "Цвет",
            "Color",
            "Reňk",
            "Couleur",
            "Colore",
            "颜色",
            "Color-o")
        add("t_size",
            "Толщина",
            "Size",
            "Galyňlyk",
            "Taille",
            "Spessore",
            "粗细",
            "Size-o")
        add("ed_done",
            "Готово",
            "Done",
            "Taýýar",
            "Terminé",
            "Fatto",
            "完成",
            "Done-o!")
        add("ed_exit",
            "Выйти без сохранения?",
            "Leave without saving?",
            "Saklamazdan çykmalymy?",
            "Quitter sans enregistrer ?",
            "Uscire senza salvare?",
            "不保存直接退出？",
            "Leave-o?")
        add("yes",
            "Да",
            "Yes",
            "Hawa",
            "Oui",
            "Sì",
            "是",
            "Yes-o")
        add("no",
            "Нет",
            "No",
            "Ýok",
            "Non",
            "No",
            "否",
            "No-o")
        add("msg_need_keep",
            "Сначала отметьте зелёным, что оставить",
            "First mark in green what to keep",
            "Ilki saklanjak zady ýaşyl bilen belläň",
            "Marquez d'abord en vert ce qu'il faut garder",
            "Prima segna in verde cosa tenere",
            "请先用绿色标出要保留的部分",
            "Green-o first-o!")
        add("msg_auto_none",
            "Зелёный фон или клетка не найдены",
            "No green background or checkerboard found",
            "Ýaşyl fon ýa-da çarhana tapylmady",
            "Aucun fond vert ni damier trouvé",
            "Nessuno sfondo verde o a scacchi trovato",
            "未找到绿色背景或格子",
            "No green-o no checker-o")
        add("msg_thinking",
            "ИИ думает…",
            "AI is thinking…",
            "AI pikir edýär…",
            "L'IA réfléchit…",
            "L'IA sta pensando…",
            "AI 正在处理…",
            "AI-o thinking-o…")
        add("msg_empty",
            "Пусто, сохранять нечего",
            "Empty, nothing to save",
            "Boş, saklamaly zat ýok",
            "Vide, rien à enregistrer",
            "Vuoto, niente da salvare",
            "内容为空，无法保存",
            "Empty-o!")
        add("canvas_size",
            "Размер холста",
            "Canvas size",
            "Holstuň ölçegi",
            "Taille du canevas",
            "Dimensione tela",
            "画布大小",
            "Canvas-o size-o")
        add("shimeji_sw",
            "Персонаж ходит сам (как Shimeji)",
            "Character roams on its own (like Shimeji)",
            "Gahryman özbaşyna gezýär (Shimeji ýaly)",
            "Le personnage se promène seul (comme Shimeji)",
            "Il personaggio gira da solo (come Shimeji)",
            "角色自己走动（像 Shimeji）",
            "Minion-o walks-o alone-o!")
        add("guide2",
            "Персонаж живёт своей жизнью, как Shimeji: ходит по экрану, лазает по краям, висит на потолке, сидит и спит. Возьмите его пальцем и бросьте: он упадёт и отскочит. Пока чат открыт, он стоит на чате. Отключить это можно в настройках.\n\nСвои персонажи: «+ Добавить своего персонажа» → «Из галереи» (редактор вырезки: отметьте, что оставить и что убрать, ИИ сам найдёт границу; есть приближение и кисть от 1 пикселя) или «Нарисовать самому» (холст). Если попросить помощника найти файл или настройку, он сам откроет нужное место и покажет.",
            "The character lives its own life like Shimeji: it walks around the screen, climbs the edges, hangs from the ceiling, sits and sleeps. Grab it with a finger and throw it: it falls and bounces. While the chat is open it stands on the chat. You can turn this off in settings.\n\nYour own characters: “+ Add your own character” → “From gallery” (cut-out editor: mark what to keep and what to remove, the AI finds the border; zoom and a brush from 1 pixel) or “Draw it myself” (canvas). If you ask the assistant to find a file or a setting, it opens the right place and shows it.",
            "Gahryman Shimeji ýaly özbaşyna ýaşaýar: ekranda gezýär, gyralary boýunça dyrmaşýar, potolokda asylýar, oturýar we ýatýar. Ony barmak bilen alyp zyňyň: ol ýykylar we towlanar. Çat açykka, ol çatyň üstünde durýar. Muny sazlamalarda öçürip bolýar.\n\nÖz gahrymanlaryňyz: «+ Öz gahrymanyňyzy goşuň» → «Galereýadan» (kesmek redaktory: saklanjak we aýrylajak zady belläň, AI serhedi özi tapar; ýakynlaşdyrmak we 1 pikselden çotga) ýa-da «Özüm çyzaryn» (holst). Kömekçiden faýl ýa-da sazlama tapmagy sorasaňyz, ol dogry ýeri özi açyp görkezer.",
            "Le personnage vit sa vie comme Shimeji : il se promène sur l'écran, grimpe sur les bords, se suspend au plafond, s'assoit et dort. Attrapez-le du doigt et lancez-le : il tombe et rebondit. Quand le chat est ouvert, il se tient dessus. Vous pouvez désactiver cela dans les réglages.\n\nVos propres personnages : « + Ajouter votre personnage » → « Depuis la galerie » (éditeur de détourage : marquez ce qu'il faut garder et retirer, l'IA trouve le contour ; zoom et pinceau dès 1 pixel) ou « Le dessiner moi-même » (canevas). Si vous demandez à l'assistant de trouver un fichier ou un réglage, il ouvre le bon endroit et vous le montre.",
            "Il personaggio vive la sua vita come Shimeji: cammina sullo schermo, si arrampica sui bordi, sta appeso al soffitto, si siede e dorme. Prendilo col dito e lancialo: cade e rimbalza. Quando la chat è aperta, sta sopra la chat. Puoi disattivarlo nelle impostazioni.\n\nI tuoi personaggi: «+ Aggiungi il tuo personaggio» → «Dalla galleria» (editor di ritaglio: segna cosa tenere e cosa togliere, l'IA trova il contorno; zoom e pennello da 1 pixel) o «Disegnalo tu» (tela). Se chiedi all'assistente di trovare un file o un'impostazione, apre il posto giusto e te lo mostra.",
            "角色像 Shimeji 一样有自己的“生活”：在屏幕上走动、爬边缘、挂在天花板上、坐下和睡觉。用手指抓起它并扔出去，它会掉落并弹跳。聊天打开时它会站在聊天框上。可以在设置中关闭。\n\n自己的角色：“+ 添加自己的角色” → “从相册选择”（抠图编辑器：标出要保留和要去掉的部分，AI 会自己找边界；支持放大，画笔最小 1 像素）或“自己绘制”（画布）。如果让助手查找文件或设置，它会直接打开对应位置并展示给你。",
            "Minion-o lives-o like Shimeji! Walk-o, climb-o, hang-o, sleep-o. Throw-o it: boing-o! Chat-o open: Minion-o stands-o on chat-o.\n\nOwn Minion-o: Add-o → gallery-o (mark green-o keep, red-o remove, AI-o finds-o border-o, zoom-o, 1 pixel-o) or Draw-o myself-o. Ask-o for file-o: Minion opens-o and shows-o! Bello!")
    }
}
