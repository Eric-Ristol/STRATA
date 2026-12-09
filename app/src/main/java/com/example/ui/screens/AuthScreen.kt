package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguageSelectorRow
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    statusBanner: String? = null,
    skipAutoSignIn: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentLanguage = LocalAppLanguage.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(skipAutoSignIn) {
        if (!skipAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(52.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.strata_launcher_emblem),
                        contentDescription = "STRATA emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                LanguageSelectorRow(
                    selectedLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    compact = true
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "STRATA",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(
                    en = "Track metabolic targets, Health Connect steps, structured workouts, weekly splits, meal plans, and AI coaching — all synced privately to your cloud account.",
                    es = "Controla tus objetivos metabólicos, pasos de Health Connect, entrenamientos estructurados, rutinas semanales, planes de comidas y entrenador IA, todo sincronizado en privado en tu cuenta.",
                    ca = "Controla els teus objectius metabòlics, passos de Health Connect, entrenaments estructurats, rutines setmanals, plans d'àpats i entrenador IA, tot sincronitzat en privat al teu compte."
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            AuthFeatureRow(
                icon = Icons.Default.Insights,
                title = tr(
                    "Dashboard, Weight & Health Connect Steps",
                    "Panel, peso y pasos con Health Connect",
                    "Tauler, pes i passos amb Health Connect"
                ),
                subtitle = tr(
                    "Live calorie rings, auto-synced daily steps with midnight reset, weekly weight trends, and 7-day compliance.",
                    "Anillos de calorías en tiempo real, pasos sincronizados con reinicio a medianoche, tendencia semanal de peso y cumplimiento de 7 días.",
                    "Anells de calories en temps real, passos sincronitzats amb reinici a mitjanit, tendència setmanal de pes i compliment de 7 dies."
                )
            )
            Spacer(Modifier.height(10.dp))
            AuthFeatureRow(
                icon = Icons.Default.CalendarMonth,
                title = tr(
                    "Workouts, Weekly Splits & Crash Recovery",
                    "Entrenos, calendario semanal y recuperación",
                    "Entrenaments, calendari setmanal i recuperació"
                ),
                subtitle = tr(
                    "Plan multi-week splits, reorder exercises, compare past sets with RPE, auto-resume logs, and view summaries.",
                    "Organiza semanas de entrenamiento, reordena ejercicios, compara series previas con RPE, retoma sesiones cerradas y consulta resúmenes.",
                    "Organitza setmanes d'entrenament, reordena exercicis, compara sèries prèvies amb RPE, reprèn sessions tancades i revisa resums."
                )
            )
            Spacer(Modifier.height(10.dp))
            AuthFeatureRow(
                icon = Icons.Default.Restaurant,
                title = tr(
                    "Editable Meal Plans & Food Catalog",
                    "Planes de comida editables y catálogo",
                    "Plans d'àpats editables i catàleg d'aliments"
                ),
                subtitle = tr(
                    "Switch daily logs and meal templates, search 60+ whole foods, add custom items, and track live macros.",
                    "Alterna entre registro diario y plantilla, busca entre más de 60 alimentos, añade alimentos propios y sigue tus macros al instante.",
                    "Alterna entre registre diari i plantilla, cerca entre més de 60 aliments, afegeix aliments propis i segueix els macros a l'instant."
                )
            )
            Spacer(Modifier.height(10.dp))
            AuthFeatureRow(
                icon = Icons.Default.AutoAwesome,
                title = tr(
                    "AI Buddy Coach & Home Widgets",
                    "Entrenador AI Buddy y widgets de inicio",
                    "Entrenador AI Buddy i ginys d'inici"
                ),
                subtitle = tr(
                    "Get data-backed insights, one-tap AI meal or workout plans, and 6 Android home screen widgets.",
                    "Obtén análisis basados en tus datos, planes de dieta o entreno en un toque y 6 widgets para tu pantalla de inicio.",
                    "Obtén anàlisis basades en les teves dades, plans de dieta o entrenament en un toc i 6 ginys per a la pantalla d'inici."
                )
            )

            Spacer(Modifier.height(28.dp))

            if (statusBanner != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_status_banner")
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            if (errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = tr(
                            "Sign in with Google",
                            "Iniciar sesión con Google",
                            "Inicia sessió amb Google"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = tr(
                    "Your logs, meal plans, and workouts sync privately via Cloud Firestore — with full JSON/CSV export and account deletion anytime.",
                    "Tus registros, planes de comidas y entrenamientos se sincronizan en privado con Cloud Firestore, con exportación JSON/CSV y eliminación de cuenta cuando quieras.",
                    "Els teus registres, plans d'àpats i entrenaments se sincronitzen en privat amb Cloud Firestore, amb exportació JSON/CSV i eliminació del compte quan vulguis."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
