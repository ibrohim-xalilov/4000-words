package uz.alien.dictup.core.data.news

import uz.alien.dictup.core.model.News
import uz.alien.dictup.core.model.NewsPoll

/**
 * Firestore hujjatini [News] ga aylantiradi. Tuzilma:
 * `news/{id}`: text, date (timestamp), image?, telegram?, poll? {question, options[], closed?}, deleted?
 */
internal object NewsDocumentParser {

    /**
     * @param date `date` maydoni millisekundda (yo'q bo'lsa null)
     * @return ko'rsatib bo'lmaydigan hujjat (o'chirilgan, sanasiz yoki bo'sh) uchun null
     */
    fun parse(id: String, data: Map<String, Any?>, date: Long?): News? {
        if (data["deleted"] == true || date == null) return null
        val text = (data["text"] as? String).orEmpty()
        val image = (data["image"] as? String)?.takeIf { it.isNotBlank() }
        val poll = parsePoll(data["poll"])
        if (text.isBlank() && poll == null && image == null) return null
        return News(
            id = id,
            text = text,
            date = date,
            image = image,
            telegram = (data["telegram"] as? String)?.takeIf { it.isNotBlank() },
            poll = poll,
        )
    }

    private fun parsePoll(value: Any?): NewsPoll? {
        val map = value as? Map<*, *> ?: return null
        val options = (map["options"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
        if (options.size < 2) return null
        return NewsPoll(
            question = map["question"]?.toString().orEmpty(),
            options = options,
            closed = map["closed"] == true,
        )
    }
}
