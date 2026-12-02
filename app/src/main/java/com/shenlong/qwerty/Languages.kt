package com.shenlong.qwerty

enum class Engine { NONE, HANGUL, KANA, PINYIN }

/**
 * Definición de un idioma.
 * rows: 3 filas de letras (cada carácter = una tecla).
 * shiftRows: filas alternas con Shift (null = usar mayúsculas).
 * alts: caracteres que salen al mantener pulsada una letra.
 */
class Lang(
    val code: String,
    val flag: String,
    val name: String,
    val rows: List<String>,
    val shiftRows: List<String>? = null,
    val engine: Engine = Engine.NONE,
    val alts: Map<String, String> = emptyMap(),
    val cased: Boolean = true
)

object Languages {
    const val DEFAULT = "es_MX"

    private val qwerty = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")

    val ALL: List<Lang> = listOf(
        Lang(
            "es_MX", "🇲🇽", "Español (México)",
            listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm"),
            alts = mapOf(
                "a" to "á", "e" to "é", "i" to "í", "o" to "ó", "u" to "úü", "n" to "ñ",
                "." to ",?!¿¡…;:", "," to ";:", "?" to "¿", "!" to "¡"
            )
        ),
        Lang(
            "en", "🇺🇸", "English", qwerty,
            alts = mapOf(
                "a" to "àáâäãå", "e" to "èéêë", "i" to "ìíîï", "o" to "òóôöõ", "u" to "ùúûü",
                "c" to "ç", "n" to "ñ", "s" to "ß", "." to ",?!…;:"
            )
        ),
        Lang(
            "ru", "🇷🇺", "Русский",
            listOf("йцукенгшщзхъ", "фывапролджэ", "ячсмитьбюё"),
            alts = mapOf("е" to "ё", "ь" to "ъ", "." to ",?!…;:")
        ),
        Lang("ja", "🇯🇵", "日本語 (ローマ字)", qwerty, engine = Engine.KANA, alts = mapOf("." to "。、？！ー")),
        Lang("zh", "🇨🇳", "中文 (拼音)", qwerty, engine = Engine.PINYIN, alts = mapOf("." to "。，？！、")),
        Lang(
            "ko", "🇰🇷", "한국어",
            listOf("ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔ", "ㅁㄴㅇㄹㅎㅗㅓㅏㅣ", "ㅋㅌㅊㅍㅠㅜㅡ"),
            shiftRows = listOf("ㅃㅉㄸㄲㅆㅛㅕㅑㅒㅖ", "ㅁㄴㅇㄹㅎㅗㅓㅏㅣ", "ㅋㅌㅊㅍㅠㅜㅡ"),
            engine = Engine.HANGUL, cased = false
        ),
        Lang(
            "pt", "🇧🇷", "Português", qwerty,
            alts = mapOf(
                "a" to "áàâãä", "e" to "éê", "i" to "í", "o" to "óôõ", "u" to "úü", "c" to "ç", "." to ",?!…;:"
            )
        ),
        Lang(
            "fr", "🇫🇷", "Français", qwerty,
            alts = mapOf(
                "a" to "àâæ", "e" to "éèêë", "i" to "îï", "o" to "ôœ", "u" to "ùûü", "c" to "ç", "y" to "ÿ",
                "." to ",?!…;:"
            )
        ),
        Lang(
            "de", "🇩🇪", "Deutsch", qwerty,
            alts = mapOf("a" to "äà", "o" to "ö", "u" to "ü", "s" to "ß", "e" to "é", "." to ",?!…;:")
        ),
        Lang(
            "it", "🇮🇹", "Italiano", qwerty,
            alts = mapOf("a" to "à", "e" to "èé", "i" to "ì", "o" to "òó", "u" to "ùú", "." to ",?!…;:")
        ),
        Lang(
            "ar", "🇸🇦", "العربية",
            listOf("ضصثقفغعهخحج", "شسيبلاتنمك", "ئءؤرىةوزظط"),
            cased = false,
            alts = mapOf("." to "،؟!؛:")
        ),
        Lang(
            "hi", "🇮🇳", "हिन्दी",
            listOf("ौैाीूबहगदजड", "ोे्िुपरकतचट", "ंमनवलसयशष"),
            shiftRows = listOf("औऐआईऊभङघधझढ", "ओएअइउफऱखथछठ", "ँणऩळऴऱऽ॰ॐ"),
            cased = false,
            alts = mapOf("." to "।,?!॥")
        ),
        Lang(
            "tr", "🇹🇷", "Türkçe",
            listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç"),
            alts = mapOf("." to ",?!…;:")
        ),
        Lang(
            "pl", "🇵🇱", "Polski", qwerty,
            alts = mapOf(
                "a" to "ą", "c" to "ć", "e" to "ę", "l" to "ł", "n" to "ń", "o" to "ó", "s" to "ś", "z" to "żź",
                "." to ",?!…;:"
            )
        ),
        Lang(
            "uk", "🇺🇦", "Українська",
            listOf("йцукенгшщзхї", "фівапролджє", "ячсмитьбюґ"),
            alts = mapOf("." to ",?!…;:", "ь" to "ъ")
        ),
        Lang(
            "nl", "🇳🇱", "Nederlands", qwerty,
            alts = mapOf(
                "a" to "áäà", "e" to "éëè", "i" to "íïî", "o" to "óöô", "u" to "úüû", "c" to "ç", "." to ",?!…;:"
            )
        ),
        Lang(
            "vi", "🇻🇳", "Tiếng Việt", qwerty,
            alts = mapOf(
                "a" to "àáảãạăằắẳẵặâầấẩẫậ", "e" to "èéẻẽẹêềếểễệ", "i" to "ìíỉĩị",
                "o" to "òóỏõọôồốổỗộơờớởỡợ", "u" to "ùúủũụưừứửữự", "y" to "ỳýỷỹỵ", "d" to "đ",
                "." to ",?!…;:"
            )
        ),
        Lang(
            "th", "🇹🇭", "ไทย",
            listOf("ๆไำพะัีรนยบล", "ฟหกดเ้่าสวง", "ผปแอิืทมใฝ"),
            shiftRows = listOf("๐\"ฎฑธํ๊ณฯญฐ,", "ฤฆฏโฌ็๋ษศซ.", "()ฉฮฺ์?ฒฬฦ"),
            cased = false,
            alts = mapOf("." to ",?!…;:")
        ),
        Lang("id", "🇮🇩", "Bahasa Indonesia", qwerty, alts = mapOf("." to ",?!…;:")),
        Lang(
            "el", "🇬🇷", "Ελληνικά",
            listOf(";ςερτυθιοπ", "ασδφγηξκλ", "ζχψωβνμ"),
            alts = mapOf(
                "α" to "ά", "ε" to "έ", "η" to "ή", "ι" to "ίϊΐ", "ο" to "ό", "υ" to "ύϋΰ", "ω" to "ώ",
                "." to ",?!…;:"
            )
        )
    )

    fun byCode(code: String): Lang? = ALL.firstOrNull { it.code == code }

    fun get(code: String): Lang = byCode(code) ?: ALL[0]

    /** Nombre corto para mostrar en la barra espaciadora. */
    fun label(l: Lang): String = l.name
}
