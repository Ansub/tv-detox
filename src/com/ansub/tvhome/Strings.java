package com.ansub.tvhome;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// The home screen's own labels and input presets, in the TV's language. App names, original
// HDMI names and the clock come from the TV already. A language without a table, or a label
// without a translation, stays in English. To add a language, add a table in the same order as EN.
final class Strings {
    private static final String[] EN = {
        "Settings", "Add app", "Network", "Offline", "Sound", "Picture",
        "Move", "Replace", "Remove from home", "Uninstall", "App info",
        "Use the arrows to move it, then press OK", "Every app is already here", "Add an app", "Replace %s", "Wallpaper", "TV settings", "Brightness",
        "Rename", "Show hidden inputs", "TV", "Laptop", "PC", "Blu-ray", "Soundbar", "Type a name…",
        "Customize", "Tiles per row", "Clock size", "Tile spacing", "Small", "Medium", "Large",
        "Compact", "Normal", "Wide", "Reset layout", "Cancel", "Reset layout?",
    };

    // Names an input can be given with the remote alone: no keyboard, no typing.
    static final String[] INPUT_PRESETS = {"TV", "PlayStation", "Xbox", "Switch", "Laptop", "PC", "Blu-ray", "Soundbar"};

    // Keyed by language ("de"), or language-country ("zh-TW") where a country writes it differently.
    private static final Map<String, String[]> LANGS = new HashMap<>();
    static {
        LANGS.put("ar", new String[] {
            "الإعدادات", "إضافة تطبيق", "الشبكة", "غير متصل", "الصوت", "الصورة",
            "نقل", "استبدال", "إزالة من الشاشة الرئيسية", "إلغاء التثبيت", "معلومات التطبيق",
            "استخدم الأسهم لنقله، ثم اضغط OK", "كل التطبيقات موجودة هنا", "إضافة تطبيق", "استبدال %s", "الخلفية", "إعدادات التلفزيون", "السطوع",
            "إعادة التسمية", "إظهار المدخلات المخفية", "تلفزيون", "حاسوب محمول", "حاسوب", "بلو راي", "مكبر صوت شريطي", "اكتب اسمًا…",
            "تخصيص", "البلاطات في الصف", "حجم الساعة", "تباعد البلاطات", "صغير", "متوسط", "كبير",
            "متقارب", "عادي", "واسع", "إعادة ضبط التخطيط", "إلغاء", "إعادة ضبط التخطيط؟",
        });
        LANGS.put("de", new String[] {
            "Einstellungen", "App hinzufügen", "Netzwerk", "Offline", "Ton", "Bild",
            "Verschieben", "Ersetzen", "Vom Startbildschirm entfernen", "Deinstallieren", "App-Info",
            "Mit den Pfeiltasten verschieben, dann OK drücken", "Alle Apps sind schon da", "App hinzufügen", "%s ersetzen", "Hintergrund", "TV-Einstellungen", "Helligkeit",
            "Umbenennen", "Ausgeblendete Eingänge anzeigen", "TV", "Laptop", "PC", "Blu-ray", "Soundbar", "Namen eingeben…",
            "Anpassen", "Kacheln pro Zeile", "Uhrgröße", "Kachelabstand", "Klein", "Mittel", "Groß",
            "Kompakt", "Normal", "Weit", "Layout zurücksetzen", "Abbrechen", "Layout zurücksetzen?",
        });
        LANGS.put("es", new String[] {
            "Ajustes", "Añadir app", "Red", "Sin conexión", "Sonido", "Imagen",
            "Mover", "Reemplazar", "Quitar del inicio", "Desinstalar", "Info. de la app",
            "Usa las flechas para moverla y pulsa OK", "Todas las apps ya están aquí", "Añadir una app", "Reemplazar %s", "Fondo de pantalla", "Ajustes de la TV", "Brillo",
            "Renombrar", "Mostrar entradas ocultas", "TV", "Portátil", "PC", "Blu-ray", "Barra de sonido", "Escribe un nombre…",
            "Personalizar", "Iconos por fila", "Tamaño del reloj", "Espaciado", "Pequeño", "Mediano", "Grande",
            "Compacto", "Normal", "Amplio", "Restablecer diseño", "Cancelar", "¿Restablecer diseño?",
        });
        LANGS.put("fr", new String[] {
            "Paramètres", "Ajouter une app", "Réseau", "Hors ligne", "Son", "Image",
            "Déplacer", "Remplacer", "Retirer de l'accueil", "Désinstaller", "Infos sur l'app",
            "Utilisez les flèches pour la déplacer, puis appuyez sur OK", "Toutes les apps sont déjà là", "Ajouter une app", "Remplacer %s", "Fond d'écran", "Paramètres du téléviseur", "Luminosité",
            "Renommer", "Afficher les entrées masquées", "TV", "Ordinateur portable", "PC", "Blu-ray", "Barre de son", "Saisir un nom…",
            "Personnaliser", "Tuiles par ligne", "Taille de l'horloge", "Espacement", "Petite", "Moyenne", "Grande",
            "Serré", "Normal", "Large", "Réinitialiser la disposition", "Annuler", "Réinitialiser la disposition ?",
        });
        LANGS.put("hi", new String[] {
            "सेटिंग्स", "ऐप जोड़ें", "नेटवर्क", "ऑफ़लाइन", "ध्वनि", "चित्र",
            "ले जाएँ", "बदलें", "होम से हटाएँ", "अनइंस्टॉल करें", "ऐप की जानकारी",
            "तीर से खिसकाएँ, फिर OK दबाएँ", "सभी ऐप पहले से यहाँ हैं", "ऐप जोड़ें", "%s बदलें", "वॉलपेपर", "टीवी सेटिंग्स", "चमक",
            "नाम बदलें", "छिपे हुए इनपुट दिखाएँ", "टीवी", "लैपटॉप", "पीसी", "ब्लू-रे", "साउंडबार", "नाम लिखें…",
            "मनपसंद बनाएं", "हर पंक्ति में टाइलें", "घड़ी का आकार", "टाइलों की दूरी", "छोटा", "मध्यम", "बड़ा",
            "कम", "सामान्य", "ज़्यादा", "लेआउट रीसेट करें", "रद्द करें", "लेआउट रीसेट करें?",
        });
        String[] id = {
            "Setelan", "Tambah aplikasi", "Jaringan", "Offline", "Suara", "Gambar",
            "Pindahkan", "Ganti", "Hapus dari beranda", "Uninstal", "Info aplikasi",
            "Gunakan tombol panah untuk memindahkan, lalu tekan OK", "Semua aplikasi sudah ada di sini", "Tambah aplikasi", "Ganti %s", "Wallpaper", "Setelan TV", "Kecerahan",
            "Ubah nama", "Tampilkan input tersembunyi", "TV", "Laptop", "PC", "Blu-ray", "Soundbar", "Ketik nama…",
            "Sesuaikan", "Ubin per baris", "Ukuran jam", "Jarak ubin", "Kecil", "Sedang", "Besar",
            "Rapat", "Normal", "Lebar", "Setel ulang tata letak", "Batal", "Setel ulang tata letak?",
        };
        LANGS.put("id", id);
        LANGS.put("in", id); // Java's old code for Indonesian, which Android still reports

        LANGS.put("it", new String[] {
            "Impostazioni", "Aggiungi app", "Rete", "Offline", "Audio", "Immagine",
            "Sposta", "Sostituisci", "Rimuovi dalla home", "Disinstalla", "Info app",
            "Usa le frecce per spostarla, poi premi OK", "Tutte le app sono già qui", "Aggiungi un'app", "Sostituisci %s", "Sfondo", "Impostazioni TV", "Luminosità",
            "Rinomina", "Mostra ingressi nascosti", "TV", "Portatile", "PC", "Blu-ray", "Soundbar", "Digita un nome…",
            "Personalizza", "Riquadri per riga", "Dimensione orologio", "Spaziatura", "Piccolo", "Medio", "Grande",
            "Compatta", "Normale", "Ampia", "Ripristina layout", "Annulla", "Ripristinare il layout?",
        });
        LANGS.put("ja", new String[] {
            "設定", "アプリを追加", "ネットワーク", "オフライン", "サウンド", "画像",
            "移動", "置き換え", "ホームから削除", "アンインストール", "アプリ情報",
            "矢印キーで移動して、OK を押してください", "すべてのアプリが追加済みです", "アプリを追加", "%s を置き換え", "壁紙", "テレビの設定", "明るさ",
            "名前を変更", "非表示の入力を表示", "テレビ", "ノートパソコン", "パソコン", "ブルーレイ", "サウンドバー", "名前を入力…",
            "カスタマイズ", "1行のタイル数", "時計のサイズ", "タイルの間隔", "小", "中", "大",
            "狭い", "標準", "広い", "レイアウトをリセット", "キャンセル", "リセットしますか？",
        });
        LANGS.put("ko", new String[] {
            "설정", "앱 추가", "네트워크", "오프라인", "소리", "화면",
            "이동", "바꾸기", "홈에서 삭제", "제거", "앱 정보",
            "화살표로 옮긴 다음 OK를 누르세요", "모든 앱이 이미 있습니다", "앱 추가", "%s 바꾸기", "배경화면", "TV 설정", "밝기",
            "이름 변경", "숨긴 입력 표시", "TV", "노트북", "PC", "블루레이", "사운드바", "이름 입력…",
            "맞춤 설정", "한 줄의 타일 수", "시계 크기", "타일 간격", "작게", "중간", "크게",
            "좁게", "보통", "넓게", "레이아웃 초기화", "취소", "레이아웃을 초기화할까요?",
        });
        LANGS.put("nl", new String[] {
            "Instellingen", "App toevoegen", "Netwerk", "Offline", "Geluid", "Beeld",
            "Verplaatsen", "Vervangen", "Van startscherm halen", "Verwijderen", "App-info",
            "Verplaats met de pijltjes en druk dan op OK", "Alle apps staan er al", "Een app toevoegen", "%s vervangen", "Achtergrond", "Tv-instellingen", "Helderheid",
            "Naam wijzigen", "Verborgen ingangen tonen", "TV", "Laptop", "PC", "Blu-ray", "Soundbar", "Typ een naam…",
            "Aanpassen", "Tegels per rij", "Klokgrootte", "Tussenruimte", "Klein", "Middelgroot", "Groot",
            "Compact", "Normaal", "Ruim", "Indeling herstellen", "Annuleren", "Indeling herstellen?",
        });
        LANGS.put("pl", new String[] {
            "Ustawienia", "Dodaj aplikację", "Sieć", "Offline", "Dźwięk", "Obraz",
            "Przenieś", "Zamień", "Usuń z ekranu głównego", "Odinstaluj", "Informacje o aplikacji",
            "Przesuń strzałkami, potem naciśnij OK", "Wszystkie aplikacje już tu są", "Dodaj aplikację", "Zamień %s", "Tapeta", "Ustawienia telewizora", "Jasność",
            "Zmień nazwę", "Pokaż ukryte wejścia", "Telewizor", "Laptop", "Komputer", "Blu-ray", "Soundbar", "Wpisz nazwę…",
            "Dostosuj", "Kafelki w rzędzie", "Rozmiar zegara", "Odstępy", "Mały", "Średni", "Duży",
            "Małe", "Normalne", "Duże", "Resetuj układ", "Anuluj", "Zresetować układ?",
        });
        LANGS.put("pt", new String[] { // Brazilian Portuguese
            "Configurações", "Adicionar app", "Rede", "Sem conexão", "Som", "Imagem",
            "Mover", "Substituir", "Remover do início", "Desinstalar", "Informações do app",
            "Use as setas para mover e depois aperte OK", "Todos os apps já estão aqui", "Adicionar um app", "Substituir %s", "Plano de fundo", "Configurações da TV", "Brilho",
            "Renomear", "Mostrar entradas ocultas", "TV", "Notebook", "PC", "Blu-ray", "Barra de som", "Digite um nome…",
            "Personalizar", "Ícones por linha", "Tamanho do relógio", "Espaçamento", "Pequeno", "Médio", "Grande",
            "Compacto", "Normal", "Amplo", "Restaurar layout", "Cancelar", "Restaurar layout?",
        });
        LANGS.put("ru", new String[] {
            "Настройки", "Добавить", "Сеть", "Нет сети", "Звук", "Изображение",
            "Переместить", "Заменить", "Убрать с главного экрана", "Удалить", "О приложении",
            "Перемещайте стрелками, затем нажмите OK", "Все приложения уже здесь", "Добавить приложение", "Заменить %s", "Обои", "Настройки телевизора", "Яркость",
            "Переименовать", "Показать скрытые входы", "Телевизор", "Ноутбук", "ПК", "Blu-ray", "Саундбар", "Введите название…",
            "Настроить", "Плиток в ряду", "Размер часов", "Интервал", "Маленький", "Средний", "Большой",
            "Узкий", "Обычный", "Широкий", "Сбросить макет", "Отмена", "Сбросить макет?",
        });
        LANGS.put("tr", new String[] {
            "Ayarlar", "Uygulama ekle", "Ağ", "Çevrimdışı", "Ses", "Görüntü",
            "Taşı", "Değiştir", "Ana ekrandan kaldır", "Kaldır", "Uygulama bilgisi",
            "Ok tuşlarıyla taşıyın, sonra OK'e basın", "Tüm uygulamalar zaten burada", "Uygulama ekle", "Değiştir: %s", "Duvar kağıdı", "TV ayarları", "Parlaklık",
            "Yeniden adlandır", "Gizli girişleri göster", "TV", "Dizüstü bilgisayar", "PC", "Blu-ray", "Soundbar", "Bir ad yazın…",
            "Özelleştir", "Satır başına kutucuk", "Saat boyutu", "Kutucuk aralığı", "Küçük", "Orta", "Büyük",
            "Dar", "Normal", "Geniş", "Düzeni sıfırla", "İptal", "Düzen sıfırlansın mı?",
        });
        LANGS.put("uk", new String[] {
            "Налаштування", "Додати додаток", "Мережа", "Офлайн", "Звук", "Зображення",
            "Перемістити", "Замінити", "Прибрати з головного екрана", "Видалити", "Інформація про додаток",
            "Переміщуйте стрілками, а потім натисніть OK", "Усі додатки вже тут", "Додати додаток", "Замінити %s", "Шпалери", "Налаштування телевізора", "Яскравість",
            "Перейменувати", "Показати приховані входи", "Телевізор", "Ноутбук", "ПК", "Blu-ray", "Саундбар", "Введіть назву…",
            "Налаштувати", "Плиток у ряду", "Розмір годинника", "Інтервал", "Малий", "Середній", "Великий",
            "Вузький", "Звичайний", "Широкий", "Скинути макет", "Скасувати", "Скинути макет?",
        });
        LANGS.put("zh", new String[] { // Simplified Chinese
            "设置", "添加应用", "网络", "未联网", "声音", "图像",
            "移动", "替换", "从主屏幕移除", "卸载", "应用信息",
            "用方向键移动，然后按 OK", "所有应用都已在这里", "添加应用", "替换 %s", "壁纸", "电视设置", "亮度",
            "重命名", "显示隐藏的输入", "电视", "笔记本电脑", "电脑", "蓝光", "条形音箱", "输入名称…",
            "自定义", "每行图标数", "时钟大小", "图标间距", "小", "中", "大",
            "紧凑", "标准", "宽松", "重置布局", "取消", "重置布局？",
        });
        String[] hant = { // Traditional Chinese
            "設定", "新增應用程式", "網路", "離線", "音效", "影像",
            "移動", "取代", "從主畫面移除", "解除安裝", "應用程式資訊",
            "使用方向鍵移動，然後按 OK", "所有應用程式都已在這裡", "新增應用程式", "取代 %s", "桌布", "電視設定", "亮度",
            "重新命名", "顯示隱藏的輸入", "電視", "筆記型電腦", "電腦", "藍光", "聲霸", "輸入名稱…",
            "自訂", "每列圖示數量", "時鐘大小", "圖示間距", "小", "中", "大",
            "緊密", "標準", "寬鬆", "重設版面配置", "取消", "重設版面配置？",
        };
        LANGS.put("zh-TW", hant);
        LANGS.put("zh-HK", hant);
        LANGS.put("zh-MO", hant);
    }

    private Strings() {}

    // For the tests: the English labels, and every language's table.
    static String[] english() { return EN; }
    static Map<String, String[]> tables() { return LANGS; }

    static String lang() { return Locale.getDefault().getLanguage(); }

    // The label in the TV's language, else the English one. Read on every call, so it follows the TV.
    static String t(String en) {
        Locale l = Locale.getDefault();
        String key = l.getLanguage() + "-" + l.getCountry();
        // Chinese can name its script outright (zh-Hant, zh-Hans-HK): that wins over the country.
        if ("zh".equals(l.getLanguage())) {
            if ("Hant".equals(l.getScript())) key = "zh-TW";
            else if ("Hans".equals(l.getScript())) key = "zh";
        }
        String[] table = LANGS.get(key);
        if (table == null) table = LANGS.get(l.getLanguage());
        if (table == null) return en;
        // A label added to EN but not yet to this table falls back to English.
        for (int i = 0; i < EN.length; i++)
            if (EN[i].equals(en)) return i < table.length ? table[i] : en;
        return en;
    }

    // An input's saved name: a preset follows the TV's language, a typed name stays as typed.
    static String inputName(String saved) {
        return Arrays.asList(INPUT_PRESETS).contains(saved) ? t(saved) : saved;
    }

    // The date above the clock: "Monday, 19 October" in English, the language's own order elsewhere.
    static String datePattern() {
        if ("en".equals(lang())) return "EEEE, d MMMM";
        return android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM");
    }
}
