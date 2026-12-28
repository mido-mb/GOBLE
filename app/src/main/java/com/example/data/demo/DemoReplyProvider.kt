package com.example.data.demo

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * DEMO ONLY — Clearly marked temporary local mock replies for UI design & preview.
 * Delete this file when connecting the live Cloudflare Worker model backend.
 */
object DemoReplyProvider {
    const val DEMO_TAG = "[رد تجريبي]"

    fun streamDemoReply(prompt: String, styleId: String): Flow<String> = flow {
        val lower = prompt.lowercase()
        val body = when {
            lower.contains("كود") || lower.contains("kotlin") || lower.contains("بريد") -> """
                هذا مثال عملي نظيف للتحقق من صيغة البريد الإلكتروني بلغة Kotlin:

                ```kotlin
                fun isValidEmail(input: String): Boolean {
                    val trimmed = input.trim()
                    val regex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}${'$'}")
                    return regex.matches(trimmed)
                }

                fun main() {
                    println(isValidEmail("user@example.com")) // true
                    println(isValidEmail("invalid-email"))    // false
                }
                ```

                - يزيل المسافات الزائدة تلقائياً.
                - يعيد `true` فقط للصيغ الصحيحة.
                - جاهز للربط مباشرة مع حقل الإدخال في Compose.

                > **$DEMO_TAG** — يُحذف هذا الرد التجريبي عند ربط الخادم.
            """.trimIndent()

            lower.contains("جدول") || lower.contains("مقارنة") || lower.contains("قارن") -> """
                إليك مقارنة واضحة ومنظمة تساعدك على اتخاذ القرار بهدوء:

                | المعيار | العمل الوظيفي | العمل الحر |
                | --- | --- | --- |
                | الاستقرار المالي | ثابت شهرياً | متغير حسب المشاريع |
                | مرونة الوقت | محددة بساعات العمل | مرونة عالية |
                | فرص التوسع | تدريجية | واسعة ومباشرة |

                **خلاصة سريعة:** إن كنت تفضّل الوضوح والاستقرار، ابدأ بالمسار الوظيفي مع تطوير مشروع جانبي هادئ.

                > **$DEMO_TAG** — يُحذف هذا الرد التجريبي عند ربط الخادم.
            """.trimIndent()

            lower.contains("لخّص") || lower.contains("تنظيم") || lower.contains("يوم") -> """
                5 خطوات عملية ليوم عمل هادئ ومنتج:

                - **حدد أولوية واحدة كبرى** قبل فتح الهاتف أو الرسائل.
                - اعمل بجلسات تركيز مدتها **45 دقيقة** ثم استرح 10 دقائق.
                - اجمع الردود السريعة والرسائل في نافذة زمنية واحدة.
                - دوّن الملاحظات والأفكار الطارئة بدلاً من مقاطعة عملك.
                - اختم يومك بمراجعة هادئة لـ 5 دقائق وتحضير بداية الغد.

                > **$DEMO_TAG** — يُحذف هذا الرد التجريبي عند ربط الخادم.
            """.trimIndent()

            else -> {
                val extra = when (styleId) {
                    "concise" -> "فهمت طلبك بوضوح: **«${prompt.take(60)}»**. هذه معاينة مختصرة لواجهة الرد الهادئ في GOBLE."
                    "detailed" -> """
                        فهمت طلبك: **«${prompt.take(80)}»**.

                        ### كيف يعمل هذا العرض؟
                        تُعرض ردود **GOBLE** بعرض كامل وبلا فقاعة ثقيلة، مع تباين مريح ومسافات هادئة تمنح الأولوية للنص.

                        - يمكنك الضغط على **نسخ** بجانب أي كود ليتحول الرمز إلى علامة صح فوراً.
                        - يمكنك تجربة تغيير الوضع (**فاتح / داكن / أسود AMOLED**) ولون التمييز من شاشة التخصيص.
                        - هذه المعاينة لا ترسل أي طلب عبر الإنترنت.
                    """.trimIndent()
                    else -> """
                        تلقّيت رسالتك: **«${prompt.take(70)}»**.

                        هذا **رد تجريبي هادئ** يوضّح شكل الخط (`IBM Plex Sans Arabic`)، وارتفاع السطر المريح، وظهور النص التدريجي دون قفز أو وميض.
                    """.trimIndent()
                }
                "$extra\n\n> **$DEMO_TAG** — يُحذف هذا الرد التجريبي عند ربط الخادم."
            }
        }

        // Ultra-fast smooth progressive streaming
        val words = body.split(" ")
        val chunkSize = 3
        for (i in words.indices step chunkSize) {
            val slice = words.subList(i, minOf(i + chunkSize, words.size)).joinToString(" ")
            emit(if (i == 0) slice else " $slice")
            delay(8L)
        }
    }
}
