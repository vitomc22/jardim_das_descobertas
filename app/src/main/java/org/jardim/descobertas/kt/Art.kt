// Port de art.js: os mesmos desenhos vetoriais, gerados como SVG.
package org.jardim.descobertas.kt

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object Art {
    private fun svg(body: String, vb: String = "0 0 120 120") = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="$vb">$body</svg>"""
    private fun n(v: Double) = String.format(Locale.US, "%.2f", v)

    private const val EYES =
        """<circle cx="48" cy="59" r="3" fill="#283e3b"/><circle cx="72" cy="59" r="3" fill="#283e3b"/><path d="M53 71q7 7 14 0" fill="none" stroke="#283e3b" stroke-width="3" stroke-linecap="round"/>"""

    fun body(kind: String, color: String = ""): String {
        val c = color.ifEmpty { "#eb6d58" }
        return when (kind) {
            "circle" -> """<circle cx="60" cy="60" r="38" fill="$c"/>"""
            "square" -> """<rect x="23" y="23" width="74" height="74" rx="9" fill="$c"/>"""
            "triangle" -> """<path d="M60 18 105 96H15Z" fill="$c" stroke-linejoin="round"/>"""
            "star" -> """<path d="m60 12 14 30 33 5-24 24 6 34-29-16-29 16 6-34-24-24 33-5Z" fill="$c"/>"""
            "apple" -> """<path d="M60 28q-3-18 16-22-1 19-16 22" fill="#5e9d70"/><path d="M60 34C9 8 13 84 40 101q12 8 20 0 16 10 29-5 32-48 6-64-17-10-35 2" fill="$c"/><path d="M37 45q-9 8-8 20" stroke="#ffc4ad" stroke-width="7" stroke-linecap="round" fill="none"/>"""
            "flower" -> """<path d="M60 60v53m0-19q-32-21-32-3 14 20 32 9m0-2q29-27 32-7-12 19-32 12" fill="#659976" stroke="#659976" stroke-width="5"/><g fill="$c"><ellipse cx="60" cy="34" rx="17" ry="22"/><ellipse cx="80" cy="51" rx="22" ry="17"/><ellipse cx="72" cy="72" rx="17" ry="22"/><ellipse cx="47" cy="72" rx="17" ry="22"/><ellipse cx="37" cy="51" rx="22" ry="17"/></g><circle cx="60" cy="54" r="19" fill="#ffdf78"/><circle cx="54" cy="52" r="2" fill="#33493a"/><circle cx="66" cy="52" r="2" fill="#33493a"/><path d="M56 60q4 4 8 0" fill="none" stroke="#33493a" stroke-width="2"/>"""
            "bird" -> """<ellipse cx="57" cy="65" rx="37" ry="32" fill="#83b7cb"/><circle cx="70" cy="41" r="24" fill="#83b7cb"/><path d="m93 42 20 9-20 9" fill="#e9ad46"/><path d="M17 66 4 42 33 56" fill="#6093ae"/><path d="M31 66q24-20 36 3-17 28-36-3" fill="#aed6df"/><circle cx="77" cy="38" r="3" fill="#283e3b"/><path d="m46 95-4 15m26-15 4 15" stroke="#c68e49" stroke-width="5"/>"""
            "sun" -> {
                val rays = (0 until 8).joinToString("") { """<path d="M60 9v9" transform="rotate(${it * 45} 60 60)"/>""" }
                """<g stroke="#efbd46" stroke-width="6" stroke-linecap="round">$rays</g><circle cx="60" cy="60" r="32" fill="#f4ca61"/>$EYES"""
            }
            "bunny" -> """<ellipse cx="43" cy="29" rx="13" ry="26" fill="#f4e9d1" transform="rotate(-14 43 29)"/><ellipse cx="77" cy="29" rx="13" ry="26" fill="#f4e9d1" transform="rotate(14 77 29)"/><ellipse cx="43" cy="27" rx="6" ry="17" fill="#edb8a6"/><ellipse cx="77" cy="27" rx="6" ry="17" fill="#edb8a6"/><ellipse cx="60" cy="101" rx="34" ry="25" fill="#e2d4b8"/><ellipse cx="60" cy="67" rx="38" ry="34" fill="#f4e9d1"/>$EYES<ellipse cx="38" cy="70" rx="7" ry="4" fill="#edb8a6"/><ellipse cx="82" cy="70" rx="7" ry="4" fill="#edb8a6"/>"""
            "cat" -> """<path d="M27 46 20 14 49 32M71 32 100 14 94 49" fill="#d7a56e"/><ellipse cx="60" cy="65" rx="43" ry="37" fill="#e7bc87"/>$EYES<path d="m23 64 21 4m-22 9 22-3m53-10-21 4m22 9-22-3" stroke="#8d6c4f" stroke-width="2"/><path d="m55 63 5 5 5-5" fill="#ce8e88"/>"""
            "fish" -> """<path d="M82 60 112 31v58Z" fill="#d9a75d"/><ellipse cx="52" cy="60" rx="40" ry="28" fill="#efbe6d"/><path d="M53 37 64 17 79 43M54 82 69 102 80 76" fill="#d9a75d"/><circle cx="30" cy="54" r="4" fill="#294b43"/><path d="M16 66q8 6 14 0" stroke="#294b43" stroke-width="2" fill="none"/>"""
            "ball" -> """<circle cx="60" cy="60" r="42" fill="#7fb8ca"/><path d="M32 28q37 28 55 59M20 68q33-32 80-22" fill="none" stroke="#e6f1ed" stroke-width="9"/><path d="M60 18q-13 37-10 84" stroke="#d3e9de" stroke-width="5" fill="none"/>"""
            "moon" -> """<path d="M78 14a44 44 0 1 0 26 67Q45 92 78 14" fill="#edc976"/><circle cx="40" cy="74" r="4" fill="#d8b263"/><circle cx="45" cy="44" r="6" fill="#d8b263"/>"""
            "house" -> """<path d="M23 49h74v58H23Z" fill="#e9c69b"/><path d="M10 52 60 9l50 43Z" fill="#c77e69"/><rect x="46" y="70" width="26" height="37" rx="3" fill="#73a493"/><rect x="30" y="59" width="14" height="15" rx="2" fill="#faf4da"/><rect x="77" y="59" width="14" height="15" rx="2" fill="#faf4da"/>"""
            "book" -> """<path d="M60 34Q32 16 10 28v69q25-10 50 6 25-16 50-6V28Q87 16 60 34" fill="#f8e4b5" stroke="#bc9a65" stroke-width="4"/><path d="M60 34v69M24 43l23 5m-23 8 23 5m-23 8 23 5m27-26 23-5m-23 18 23-5m-23 18 23-5" fill="none" stroke="#bc9a65" stroke-width="3"/>"""
            "letters" -> """<text x="10" y="84" font-family="serif" font-weight="bold" font-size="75" fill="#8e729e">Aa</text>"""
            "clock" -> clockBody(3)
            "socks" -> sockBody("#83b7cb", "stripes")
            "cup" -> cupBody(1.0)
            "tower" -> towerBody(listOf("#5799be", "#68a585"))
            "container" -> containerBody("inside")
            "colorpath" -> """<circle cx="25" cy="60" r="20" fill="#e87961"/><circle cx="60" cy="60" r="20" fill="#5799be"/><circle cx="95" cy="60" r="20" fill="#e87961"/>"""
            "leaf" -> """<path d="M60 103V45" stroke="#347665" stroke-width="7" stroke-linecap="round"/><path d="M59 70Q8 72 15 25q46-8 44 45" fill="#7cb78f"/><path d="M60 51q-5-43 43-41 7 43-43 41" fill="#47977e"/>"""
            "duck" -> """<ellipse cx="58" cy="72" rx="37" ry="26" fill="#f3d266"/><circle cx="77" cy="40" r="22" fill="#f3d266"/><path d="M97 38l18 6-18 8z" fill="#e9933c"/><path d="M23 68l-14-14 23 3z" fill="#e5bd4b"/><path d="M36 68q20-16 33 4-15 22-33-4" fill="#fbe28d"/><circle cx="83" cy="36" r="3.5" fill="#283e3b"/><path d="M46 97l-3 11m16-11l3 11" stroke="#d98134" stroke-width="4.5" stroke-linecap="round"/>"""
            "spring" -> """<path d="M26 24C94 24 94 46 26 46C94 46 94 68 26 68C94 68 94 90 26 90" fill="none" stroke="#5799be" stroke-width="11" stroke-linecap="round" stroke-linejoin="round"/><path d="M26 24h18m32 66H94" stroke="#3b779b" stroke-width="10" stroke-linecap="round"/>"""
            "snail" -> """<path d="M16 84q40-4 76-2 14-2 14-14 0-12-8-14" fill="none" stroke="#d9be91" stroke-width="18" stroke-linecap="round"/><circle cx="52" cy="60" r="28" fill="#c78d57"/><path d="M52 60m-6 0a6 6 0 1 1 12 0a12 12 0 1 1 -24 0a18 18 0 1 1 36 0" fill="none" stroke="#8e5d34" stroke-width="4" stroke-linecap="round"/><path d="M96 58l7-18m-11 19l-1-19" stroke="#c3a476" stroke-width="3.5" stroke-linecap="round"/><circle cx="103" cy="39" r="3.5" fill="#283e3b"/><circle cx="91" cy="39" r="3.5" fill="#283e3b"/>"""
            "drum" -> """<rect x="20" y="42" width="80" height="52" rx="10" fill="#e87961"/><ellipse cx="60" cy="42" rx="40" ry="13" fill="#fff5da" stroke="#c8963c" stroke-width="4"/><path d="M20 56l20 34 20-34 20 34 20-34" fill="none" stroke="#fff5da" stroke-width="5" stroke-linejoin="round"/><path d="M36 16l22 24m26-24L62 40" stroke="#7f5b3a" stroke-width="5" stroke-linecap="round"/><circle cx="35" cy="15" r="5" fill="#d9a75d"/><circle cx="85" cy="15" r="5" fill="#d9a75d"/>"""
            "wing" -> """<path d="M18 82Q24 28 102 22Q96 54 68 62Q86 68 58 84Q40 94 18 82Z" fill="#a8d1e3" stroke="#5c91ab" stroke-width="3" stroke-linejoin="round"/><path d="M30 70q24-18 52-24m-44 36q18-10 34-14" fill="none" stroke="#f0f8fb" stroke-width="5" stroke-linecap="round"/>"""
            "road" -> """<path d="M16 106L44 18h32l28 88Z" fill="#6f7c78"/><path d="M16 106L44 18m60 88L76 18" stroke="#c6d0c7" stroke-width="4"/><path d="M60 28v12m0 14v14m0 14v16" stroke="#f4d46b" stroke-width="6" stroke-linecap="round"/>"""
            "hand" -> """<g fill="#f0c7a4" stroke="#c5946d" stroke-width="2.5"><rect x="24" y="34" width="12" height="36" rx="6" transform="rotate(-12 30 52)"/><rect x="39" y="18" width="13" height="44" rx="6.5"/><rect x="55" y="14" width="13" height="48" rx="6.5"/><rect x="71" y="20" width="13" height="42" rx="6.5"/><rect x="82" y="50" width="13" height="28" rx="6.5" transform="rotate(35 88 64)"/><rect x="28" y="54" width="54" height="48" rx="22"/></g>"""
            "bread" -> """<path d="M16 74q0-34 44-34t44 34q0 18-18 18H34Q16 92 16 74Z" fill="#dca45c" stroke="#ab7433" stroke-width="3"/><path d="M39 46l-5 14m26-16l-5 16m26-12l-5 14" stroke="#f5d59c" stroke-width="6" stroke-linecap="round"/>"""
            "bee" -> """<ellipse cx="46" cy="36" rx="18" ry="11" fill="#e6f2f5" transform="rotate(-24 46 36)"/><ellipse cx="74" cy="36" rx="18" ry="11" fill="#e6f2f5" transform="rotate(24 74 36)"/><ellipse cx="60" cy="66" rx="34" ry="26" fill="#f3c94e"/><path d="M44 43v46m16-49v52m16-49v46" stroke="#3b332b" stroke-width="9"/><circle cx="35" cy="61" r="3.5" fill="#283e3b"/><path d="M26 68l-9 4" stroke="#3b332b" stroke-width="4" stroke-linecap="round"/>"""
            "sheep" -> """<g fill="#f6f4ec" stroke="#d5cfc0" stroke-width="2"><circle cx="42" cy="54" r="20"/><circle cx="60" cy="46" r="22"/><circle cx="79" cy="56" r="20"/><circle cx="46" cy="74" r="19"/><circle cx="72" cy="75" r="19"/></g><rect x="44" y="86" width="8" height="20" rx="4" fill="#5e5750"/><rect x="68" y="86" width="8" height="20" rx="4" fill="#5e5750"/><ellipse cx="60" cy="62" rx="18" ry="16" fill="#6b635b"/><ellipse cx="40" cy="58" rx="9" ry="5" fill="#6b635b" transform="rotate(-20 40 58)"/><ellipse cx="80" cy="58" rx="9" ry="5" fill="#6b635b" transform="rotate(20 80 58)"/><circle cx="54" cy="60" r="2.8" fill="#fff"/><circle cx="66" cy="60" r="2.8" fill="#fff"/>"""
            "ring" -> """<circle cx="60" cy="68" r="30" fill="none" stroke="#e9bd46" stroke-width="11"/><path d="M60 16l18 16-18 16-18-16Z" fill="#68b7d4" stroke="#3f8aa8" stroke-width="3"/><path d="M52 28l8-7 8 7" fill="none" stroke="#d7f3fc" stroke-width="3" stroke-linecap="round"/>"""
            "brush" -> """<path d="M84 18l16 16-42 42-16-16Z" fill="#c98f57"/><path d="M44 58l16 16-10 10-16-16Z" fill="#a8b5b2"/><path d="M35 68q-18 6-19 34 26-2 35-18Z" fill="#e87961"/>"""
            "boot" -> """<path d="M36 20h34v44l28 10q8 4 8 14v8q0 6-6 6H30q-6 0-6-6V26q0-6 6-6Z" fill="#589cd4" stroke="#3a74a4" stroke-width="3"/><rect x="30" y="90" width="76" height="12" rx="4" fill="#3a6670"/><path d="M36 32h34m-34 12h16m-16 12h16" stroke="#eaf4fa" stroke-width="4" stroke-linecap="round"/>"""
            "drop" -> """<path d="M60 14Q24 54 24 76a36 36 0 0 0 72 0Q96 54 60 14Z" fill="#6cb4dc"/><path d="M42 74q0 14 14 16" fill="none" stroke="#d5eef9" stroke-width="6" stroke-linecap="round"/>"""
            "frog" -> """<circle cx="38" cy="36" r="14" fill="#6ab06e"/><circle cx="82" cy="36" r="14" fill="#6ab06e"/><circle cx="38" cy="35" r="7" fill="#fff"/><circle cx="82" cy="35" r="7" fill="#fff"/><circle cx="38" cy="35" r="3.5" fill="#283e3b"/><circle cx="82" cy="35" r="3.5" fill="#283e3b"/><ellipse cx="60" cy="70" rx="42" ry="30" fill="#6ab06e"/><ellipse cx="60" cy="79" rx="28" ry="15" fill="#bfe2b4"/><path d="M40 72q20 14 40 0" fill="none" stroke="#294b43" stroke-width="3.5" stroke-linecap="round"/><circle cx="30" cy="68" r="5" fill="#e9a091" opacity=".7"/><circle cx="90" cy="68" r="5" fill="#e9a091" opacity=".7"/>"""
            "rock" -> """<path d="M16 94Q14 54 44 46q16-18 40-4 24 8 22 52Z" fill="#98a49c"/><path d="M26 88q6-26 24-28 8 10 22 8" fill="none" stroke="#b8c4bc" stroke-width="5" stroke-linecap="round"/><path d="M18 94h84" stroke="#6f7c74" stroke-width="6" stroke-linecap="round"/>"""
            "rhyme" -> """<circle cx="38" cy="64" r="24" fill="#f3d266"/><circle cx="82" cy="64" r="24" fill="#e7bc87"/><path d="M52 28q8-12 16 0" fill="none" stroke="#d46b5c" stroke-width="5" stroke-linecap="round"/><path d="M68 20v10h-10" fill="none" stroke="#d46b5c" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/><circle cx="32" cy="60" r="3" fill="#283e3b"/><circle cx="44" cy="60" r="3" fill="#283e3b"/><circle cx="76" cy="60" r="3" fill="#283e3b"/><circle cx="88" cy="60" r="3" fill="#283e3b"/><path d="M32 70q6 5 12 0m32 0q6 5 12 0" fill="none" stroke="#283e3b" stroke-width="2.5" stroke-linecap="round"/>"""
            "sound" -> """<path d="M24 48h18l24-20v64L42 72H24a6 6 0 0 1-6-6V54a6 6 0 0 1 6-6Z" fill="#e99357"/><path d="M78 44q12 16 0 32m14-44q20 28 0 56" fill="none" stroke="#c96f3a" stroke-width="6" stroke-linecap="round"/>"""
            "emotion" -> emotionBody("happy")
            "dragfit" -> """<rect x="18" y="24" width="38" height="38" rx="6" fill="none" stroke="#5799be" stroke-width="5" stroke-dasharray="7 5"/><rect x="58" y="54" width="40" height="40" rx="8" fill="#5799be"/><path d="M40 42l22 18" stroke="#347b65" stroke-width="5" stroke-linecap="round" stroke-dasharray="5 5"/>"""
            "puzzle" -> """<rect x="20" y="20" width="38" height="38" rx="7" fill="#68a585"/><rect x="62" y="20" width="38" height="38" rx="7" fill="#e9bd46"/><rect x="20" y="62" width="38" height="38" rx="7" fill="#5799be"/><rect x="62" y="62" width="38" height="38" rx="7" fill="none" stroke="#92b4ad" stroke-width="4" stroke-dasharray="7 5"/>"""
            "trace" -> """<path d="M18 88Q40 16 64 60T102 28" fill="none" stroke="#b9a8d4" stroke-width="10" stroke-linecap="round" stroke-dasharray="10 10"/><circle cx="18" cy="88" r="9" fill="#347b65"/><circle cx="102" cy="28" r="9" fill="#efbd46"/>"""
            "arrows" -> """<rect x="20" y="20" width="80" height="80" rx="14" fill="#fffdf7" stroke="#92b4ad" stroke-width="4"/><path d="M46 60h30M66 48l12 12-12 12" fill="none" stroke="#347b65" stroke-width="8" stroke-linecap="round" stroke-linejoin="round"/><circle cx="38" cy="60" r="8" fill="#e9bd46"/>"""
            "dualsort" -> """<path d="M36 18l22 38H14Z" fill="#589cd4"/><circle cx="84" cy="38" r="20" fill="#eb6d58"/><circle cx="36" cy="86" r="20" fill="#589cd4"/><rect x="66" y="68" width="36" height="36" rx="6" fill="#eb6d58"/>"""
            "music" -> """<path d="M46 84V30l46-12v54" fill="none" stroke="#e9a94b" stroke-width="8" stroke-linecap="round" stroke-linejoin="round"/><circle cx="34" cy="84" r="14" fill="#e87961"/><circle cx="80" cy="72" r="14" fill="#589cd4"/>"""
            else -> body("star", "#efbd46")
        }
    }

    fun icon(kind: String, color: String = "") = svg(body(kind, color))

    private fun emotionBody(kind: String): String = when (kind) {
        "happy" -> """<circle cx="60" cy="60" r="46" fill="#f7d86b" stroke="#d9b441" stroke-width="4"/><circle cx="42" cy="52" r="5" fill="#283e3b"/><circle cx="78" cy="52" r="5" fill="#283e3b"/><ellipse cx="32" cy="67" rx="8" ry="5" fill="#f0a896" opacity=".8"/><ellipse cx="88" cy="67" rx="8" ry="5" fill="#f0a896" opacity=".8"/><path d="M38 70q22 24 44 0" fill="none" stroke="#283e3b" stroke-width="5" stroke-linecap="round"/>"""
        "sad" -> """<circle cx="60" cy="60" r="46" fill="#a8cde0" stroke="#7aa3b8" stroke-width="4"/><path d="M32 42l16-4m40 4l-16-4" stroke="#283e3b" stroke-width="4" stroke-linecap="round"/><circle cx="43" cy="54" r="5" fill="#283e3b"/><circle cx="77" cy="54" r="5" fill="#283e3b"/><path d="M42 84q18-18 36 0" fill="none" stroke="#283e3b" stroke-width="5" stroke-linecap="round"/><path d="M81 62q-6 10 0 14 6-4 0-14Z" fill="#468cc4"/>"""
        "angry" -> """<circle cx="60" cy="60" r="46" fill="#ec8c7a" stroke="#c96857" stroke-width="4"/><path d="M32 42l18 9m38-9l-18 9" stroke="#283e3b" stroke-width="5" stroke-linecap="round"/><circle cx="43" cy="56" r="5" fill="#283e3b"/><circle cx="77" cy="56" r="5" fill="#283e3b"/><path d="M40 84q20-16 40 0" fill="none" stroke="#283e3b" stroke-width="5" stroke-linecap="round"/>"""
        "surprised" -> """<circle cx="60" cy="60" r="46" fill="#cbbbe3" stroke="#9e89bd" stroke-width="4"/><path d="M33 38q10-9 20 0m14 0q10-9 20 0" fill="none" stroke="#283e3b" stroke-width="4" stroke-linecap="round"/><circle cx="43" cy="54" r="6" fill="#283e3b"/><circle cx="77" cy="54" r="6" fill="#283e3b"/><ellipse cx="60" cy="80" rx="10" ry="13" fill="#fffaf0" stroke="#283e3b" stroke-width="4.5"/>"""
        else -> """<circle cx="60" cy="60" r="46" fill="#b6dcd2" stroke="#7fb3a6" stroke-width="4"/><path d="M32 42l16-6m40 6l-16-6" stroke="#283e3b" stroke-width="4" stroke-linecap="round"/><circle cx="43" cy="55" r="9" fill="#fff"/><circle cx="77" cy="55" r="9" fill="#fff"/><circle cx="43" cy="55" r="4" fill="#283e3b"/><circle cx="77" cy="55" r="4" fill="#283e3b"/><path d="M38 80q8-7 15 0t14 0 15 0" fill="none" stroke="#283e3b" stroke-width="4.5" stroke-linecap="round"/>"""
    }
    fun emotion(kind: String) = svg(emotionBody(kind))

    private fun sockBody(color: String, pattern: String): String {
        val marks = if (pattern == "dots") """<circle cx="61" cy="52" r="4"/><circle cx="77" cy="66" r="4"/><circle cx="61" cy="81" r="4"/>"""
        else """<path d="M48 48h37M48 64h37M48 80h32" stroke="#fff7de" stroke-width="6"/>"""
        return """<path d="M45 15h42v64q0 28-30 29H30q-23 0-15-19 3-8 17-10l13-2Z" fill="$color" stroke="#607f80" stroke-width="2"/><path d="M45 15h42v14H45Z" fill="#fff7de"/><g fill="#fff7de">$marks</g>"""
    }
    fun sock(color: String, pattern: String) = svg(sockBody(color, pattern))

    private fun cupBody(amount: Double): String {
        val top = 91.0 - amount * 64.0
        val water = if (amount > 0) """<path d="M${n(31 + (top - 17) * 7 / 84)} ${n(top)}h${n(58 - (top - 17) * 14 / 84)}L80 98H40Z" fill="#8fc5db"/>""" else ""
        return """<path d="M31 17h58l-7 84H38Z" fill="#f3f7f2" stroke="#709a97" stroke-width="4"/>$water<path d="M46 31v25" stroke="#fff" stroke-width="5" stroke-linecap="round"/>"""
    }
    fun cup(amount: Double) = svg(cupBody(amount))

    private fun miniFlower(x: Double, y: Double, size: Double) = """<g transform="translate(${n(x)} ${n(y)}) scale(${n(size / 120)})">${body("flower")}</g>"""

    private fun containerBody(place: String): String {
        val inside = place == "inside"
        return """<rect x="9" y="32" width="73" height="72" rx="8" fill="#f1dfbd" stroke="#bb9a6b" stroke-width="3"/><path d="M14 47h63" stroke="#d3b78c" stroke-width="2"/>""" +
            miniFlower(if (inside) 43.0 else 89.0, if (inside) 47.0 else 49.0, 29.0)
    }
    fun container(place: String) = svg(containerBody(place))

    private fun towerBody(colors: List<String>): String {
        val cnt = colors.size.toDouble()
        return colors.mapIndexed { i, c ->
            """<rect x="${n(20 + i * 4.0)}" y="${n((120 + (cnt - 2) * 27) / 2 - i * 27)}" width="${n(80 - i * 8.0)}" height="24" rx="5" fill="$c" stroke="#fff7e6" stroke-width="2"/>"""
        }.joinToString("")
    }
    fun tower(colors: List<String>) = svg(towerBody(colors))

    fun position(dir: String): String {
        val (x, y) = when (dir) { "above" -> 46.0 to 0.0; "below" -> 46.0 to 92.0; "left" -> 0.0 to 46.0; else -> 92.0 to 46.0 }
        return svg("""<rect x="40" y="40" width="40" height="40" rx="5" fill="#debd8c"/><path d="M40 50h40m-20-10v40" stroke="#c4a474" stroke-width="2"/>""" + miniFlower(x, y, 28.0))
    }

    private fun clockBody(hour: Int): String {
        val angle = hour * PI / 6
        val nums = (0 until 12).joinToString("") {
            val a = (it + 1) * PI / 6
            """<text x="${n(60 + 43 * sin(a))}" y="${n(64 - 43 * cos(a))}" text-anchor="middle" font-size="11" font-family="sans-serif" fill="#46625c">${it + 1}</text>"""
        }
        return """<circle cx="60" cy="60" r="56" fill="#fffaf0" stroke="#92b4ad" stroke-width="5"/>$nums<path d="M60 60V27" stroke="#659a8c" stroke-width="4" stroke-linecap="round"/><path d="M60 60L${n(60 + 25 * sin(angle))} ${n(60 - 25 * cos(angle))}" stroke="#294b43" stroke-width="6" stroke-linecap="round"/><circle cx="60" cy="60" r="4" fill="#294b43"/>"""
    }
    fun clock(hour: Int) = svg(clockBody(hour))

    fun garden() = svg(
        """<circle cx="397" cy="68" r="42" fill="#f8d47c"/><path d="M57 63q10-26 31-10 20-34 40 0 23-8 28 14H57" fill="#fff" opacity=".8"/><path d="M7 256Q148 136 285 239q144-100 235-22v83H7" fill="#b7d4b1"/><path d="M2 290q142-89 278-19 147-62 240-13v42H2" fill="#8fba96"/><path d="M332 248v-98" stroke="#8c9a73" stroke-width="14"/><ellipse cx="332" cy="119" rx="61" ry="80" fill="#6d9d7b"/><ellipse cx="300" cy="125" rx="22" ry="40" fill="#7aab86"/>""" +
            """<g transform="translate(160 130) scale(1.25)">${body("bunny")}</g><g transform="translate(63 161) scale(.7)">${body("flower")}</g><g transform="translate(396 179) scale(.65)">${body("bird")}</g><g transform="translate(352 239) scale(.45)">${body("flower", "#f4cd64")}</g>""",
        "0 0 520 300",
    )

    private val singleTiles = setOf(
        "flower", "letters", "book", "clock", "socks", "cup", "tower", "container", "colorpath",
        "rhyme", "sound", "emotion", "dragfit", "puzzle", "trace", "arrows", "dualsort", "music",
    )
    fun tileWide(kind: String) = kind !in singleTiles

    fun tile(kind: String): String {
        if (kind in singleTiles) return icon(kind)
        val (a, b) = when (kind) {
            "shapes" -> "circle" to "triangle"; "count" -> "apple" to "apple"; "memory" -> "bird" to "bird"
            "pattern" -> "circle" to "star"; "odd" -> "circle" to "square"; "sum" -> "apple" to "star"
            "order" -> "triangle" to "star"; else -> "leaf" to "sun"
        }
        val ca = if (kind == "pattern") "#8c7db3" else "#edab69"
        val cb = if (kind == "pattern") "#8c7db3" else "#62a58e"
        return svg(body(a, ca) + """<g transform="translate(120 0)">${body(b, cb)}</g>""", "0 0 240 120")
    }
}
