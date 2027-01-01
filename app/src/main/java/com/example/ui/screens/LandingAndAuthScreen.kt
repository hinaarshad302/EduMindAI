package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.GoogleSignInButton
import com.example.data.SAAS_PLANS
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.BrandMark
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.LocalIsUrdu
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState

@Composable
fun LandingAndAuthScreen(
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val isUrdu = LocalIsUrdu.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var authError by remember { mutableStateOf<String?>(null) }

    val features = remember(isUrdu) {
        if (isUrdu) listOf(
            Triple(Icons.Default.AutoAwesome, "اے آئی ٹیوٹر", "انگریزی، اردو اور رومن اردو میں ۶ حصوں پر مشتمل واضح وضاحت۔"),
            Triple(Icons.Default.Description, "اسمارٹ اے آئی نوٹس", "مضمون اور موضوع کے مطابق فوری مختصر اور تفصیلی نوٹس بنائیں۔"),
            Triple(Icons.Default.PictureAsPdf, "پی ڈی ایف اسسٹنٹ", "فون کی پی ڈی ایف کھولیں اور صفحات کا اے آئی خلاصہ و MCQs حاصل کریں۔"),
            Triple(Icons.Default.MenuBook, "پاسٹ پیپرز اور سالور", "اصلی پیپرز جمع کریں اور قدم بہ قدم اے آئی حل سیکھیں۔"),
            Triple(Icons.Default.Quiz, "کوئز اور فلیش کارڈز", "خودکار معروضی امتحانات، وضاحت اور یادداشتی کارڈز۔"),
            Triple(Icons.Default.Translate, "مکمل اردو RTL", "ایک کلک پر پورا انٹرفیس اردو اور دائیں سے بائیں (RTL) کریں۔")
        ) else listOf(
            Triple(Icons.Default.AutoAwesome, "AI Tutor", "6-part structured explanations in English, Urdu, and Roman Urdu."),
            Triple(Icons.Default.Description, "Smart AI Notes", "Generate revision, lecture, or exam notes and export as PDF."),
            Triple(Icons.Default.PictureAsPdf, "PDF AI Assistant", "Pick PDFs locally, view pages, and analyze with multimodal Gemini."),
            Triple(Icons.Default.MenuBook, "Past Paper Solver", "Submit real papers and learn step-by-step AI solutions clearly labeled."),
            Triple(Icons.Default.Quiz, "Quizzes & Flashcards", "Auto-generated MCQs with explanations and flip-card active recall."),
            Triple(Icons.Default.Translate, "Full English & Urdu RTL", "Instant interface switching with true LTR/RTL layout mirroring.")
        )
    }

    val faqs = remember(isUrdu) {
        if (isUrdu) listOf(
            "کیا میں اردو اور رومن اردو میں سوال پوچھ سکتا ہوں؟" to "جی ہاں! اے آئی ٹیوٹر انگریزی، اردو اور رومن اردو تینوں کو سمجھتا ہے اور آپ کی پسندیدہ زبان میں جواب دیتا ہے۔",
            "کیا میرا تعلیمی ڈیٹا محفوظ ہے؟" to "آپ کا تمام ڈیٹا گوگل سائن اِن اور فائربیس سیکیورٹی رولز کے ذریعے آپ کے اکاؤنٹ تک محدود ہے۔",
            "کیا پی ڈی ایف فائلیں محفوظ رہتی ہیں؟" to "آپ کی پی ڈی ایف فائلیں آپ کے ڈیوائس پر رہتی ہیں اور ان کا میٹا ڈیٹا اور خلاصہ فائربیس میں محفوظ ہوتا ہے۔"
        ) else listOf(
            "Can I ask questions in Urdu or Roman Urdu?" to "Yes! Our Gemini-powered AI Tutor understands English, Urdu script, and Roman Urdu, and replies in your preferred AI language.",
            "How is my study data protected?" to "Every user's notes, chats, quizzes, and schedules are isolated under their own Firebase Auth UID with strict Firestore rules.",
            "Does EduMind AI fabricate official past papers?" to "Never. Only admin-reviewed or user-submitted papers appear in the library, and AI solutions are clearly marked."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header bar
        Surface(
            color = edu.sidebar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BrandMark(compact = true, onDark = true)
                LanguageSelectorPill(
                    currentLanguage = appLanguage,
                    onToggleLanguage = onLanguageChange,
                    darkSurface = true
                )
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    MediumToneCard(contentPadding = PaddingValues(0.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            val previewPainter = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.img_hero_learning)
                            } else null
                            AsyncImage(
                                model = R.drawable.img_hero_learning,
                                contentDescription = strings.heroTitle,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                edu.sidebar.copy(alpha = 0.15f),
                                                edu.sidebar.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(
                                    text = "English (EN) • اردو (UR)",
                                    color = edu.onSidebar
                                )
                                Text(
                                    text = strings.heroTitle,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = edu.onSidebar
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.heroSubtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = edu.textSecondary
                            )

                            authError?.let { err ->
                                AiErrorBanner(message = err, onDismiss = { authError = null })
                            }

                            GoogleSignInButton(
                                label = strings.startLearningFree + " • Google",
                                onAuthSuccess = {
                                    authError = null
                                    onAuthSuccess()
                                },
                                onAuthError = { authError = it }
                            )

                            OutlinedButton(
                                onClick = { scope.launch { listState.animateScrollToItem(1) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("explore_features_button")
                            ) {
                                Text(strings.exploreFeatures, style = MaterialTheme.typography.labelLarge)
                            }

                            Text(
                                text = strings.authNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = edu.textSecondary
                            )
                        }
                    }
                }
            }

            // Features section
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.featuresHeading,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    features.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { (icon, title, desc) ->
                                FeatureTile(
                                    icon = icon,
                                    title = title,
                                    description = desc,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Pricing preview
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.pricingHeading,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    SAAS_PLANS.forEach { plan ->
                        MediumToneCard(secondary = plan.tier == "PRO") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUrdu) plan.nameUr else plan.nameEn,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = plan.price,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val feats = if (isUrdu) plan.featuresUr else plan.featuresEn
                            feats.forEach { f ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = edu.success,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(f, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                                }
                            }
                        }
                    }
                    Text(
                        text = strings.billingNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = edu.textSecondary
                    )
                }
            }

            // Demo Testimonials (clearly labeled)
            item {
                MediumToneCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    secondary = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isUrdu) "طلباء کے تاثرات" else "Student Stories",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        StatusBadge(text = strings.demoTestimonialsBadge, color = edu.warning)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (isUrdu)
                            "\"اے آئی ٹیوٹر کی اردو اور رومن اردو وضاحت نے ڈیٹا اسٹرکچرز جیسے مشکل مضمون کو آسان بنا دیا۔\""
                        else
                            "\"Switching between English notes and Urdu explanations helped me prepare for finals much faster.\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isUrdu) "— عائشہ کے، کمپیوٹر سائنس (نمونہ)" else "— Ayesha K., CS Undergraduate (Demo Profile)",
                        style = MaterialTheme.typography.labelSmall,
                        color = edu.textSecondary
                    )
                }
            }

            // FAQs
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.faqHeading,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    faqs.forEach { (q, a) ->
                        FaqAccordionItem(question = q, answer = a)
                    }
                }
            }

            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "${strings.appName} — ${strings.tagline}",
                        style = MaterialTheme.typography.labelMedium,
                        color = edu.textSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    MediumToneCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
    }
}

@Composable
private fun FaqAccordionItem(question: String, answer: String) {
    var expanded by remember { mutableStateOf(false) }
    val edu = LocalEduColors.current
    MediumToneCard(
        onClick = { expanded = !expanded },
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = question,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = edu.textSecondary
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = answer,
                style = MaterialTheme.typography.bodySmall,
                color = edu.textSecondary
            )
        }
    }
}
