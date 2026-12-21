package org.natuportal.natueve.platform

import org.natuportal.natueve.domain.event.TagNameNormalizer
import java.text.Normalizer
import java.util.Locale

/** タグ名を NFKC で正規化し、小文字にそろえる（Web の normalizeTagName と同じ）。 */
object NfkcTagNameNormalizer : TagNameNormalizer {
    override fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
}
