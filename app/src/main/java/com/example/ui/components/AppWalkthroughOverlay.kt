package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr

/**
 * Local per-account preference store for tracking whether the post-sign-in walkthrough
 * has already been seen on this device.
 */
object WalkthroughPrefsStore {
    private const val PREFS_NAME = "ironmetric_walkthrough_prefs"
    private const val KEY_PREFIX = "walkthrough_completed_"

    fun isCompleted(context: Context, userId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("$KEY_PREFIX$userId", false)
    }

    fun markCompleted(context: Context, userId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("$KEY_PREFIX$userId", true).apply()
    }

    fun clearForUser(context: Context, userId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_PREFIX$userId").apply()
    }
}

private data class WalkthroughStep(
    val badge: String,
    val title: String,
    val description: String,
    val tips: List<String>,
    val icon: ImageVector,
    val targetDestination: DiskNavDestination,
    val highlightRadialDisk: Boolean = false
)

private fun buildWalkthroughSteps(lang: AppLanguage): List<WalkthroughStep> = listOf(
    WalkthroughStep(
        badge = lang.pick("Navigation", "Navegación", "Navegació"),
        title = lang.pick(
            "Navigate with the Radial Disk",
            "Navega con el disco radial",
            "Navega amb el disc radial"
        ),
        description = lang.pick(
            "STRATA keeps screens clean with a one-handed radial disk anchored at the bottom center.",
            "STRATA mantiene las pantallas despejadas con un disco radial inferior pensado para usarse con una mano.",
            "STRATA manté les pantalles netes amb un disc radial inferior pensat per fer-lo servir amb una sola mà."
        ),
        tips = listOf(
            lang.pick(
                "Press & hold the bottom circular disk to fan out all 5 sections.",
                "Mantén pulsado el disco circular inferior para desplegar las 5 secciones.",
                "Mantén premut el disc circular inferior per desplegar les 5 seccions."
            ),
            lang.pick(
                "Slide your thumb toward any icon and release to jump straight there.",
                "Desliza el pulgar hacia cualquier icono y suelta para abrir esa pantalla.",
                "Llisca el polze cap a qualsevol icona i deixa anar per obrir-la directament."
            ),
            lang.pick(
                "Release near the center disk anytime to cancel without switching.",
                "Suelta cerca del centro en cualquier momento para cancelar sin cambiar de vista.",
                "Deixa anar a prop del centre en qualsevol moment per cancel·lar sense canviar de pantalla."
            )
        ),
        icon = Icons.Default.TouchApp,
        targetDestination = DiskNavDestination.DASHBOARD,
        highlightRadialDisk = true
    ),
    WalkthroughStep(
        badge = lang.pick("1 · Dashboard", "1 · Panel", "1 · Tauler"),
        title = lang.pick(
            "Daily Telemetry & Live Steps",
            "Telemetría diaria y pasos en vivo",
            "Telemetria diària i passos en directe"
        ),
        description = lang.pick(
            "Check your calories, macros, steps, and 7-day compliance at a glance every day.",
            "Consulta tus calorías, macros, pasos y constancia de 7 días de un solo vistazo.",
            "Consulta les calories, macros, passos i constància de 7 dies d'un sol cop d'ull."
        ),
        tips = listOf(
            lang.pick(
                "Connect Health Connect in the Daily Steps card for live synced steps that reset automatically at midnight.",
                "Conecta Health Connect en la tarjeta de Pasos diarios para sincronizarlos automáticamente con reinicio a medianoche.",
                "Connecta Health Connect a la targeta de Passos diaris per sincronitzar-los automàticament amb reinici a mitjanit."
            ),
            lang.pick(
                "Use Quick Actions to log your weight or jump into Progress Graphs and strength milestones.",
                "Usa los accesos rápidos para registrar tu peso o abrir las gráficas de progreso y récords de fuerza.",
                "Fes servir els accessos ràpids per registrar el pes o obrir les gràfiques de progrés i rècords de força."
            )
        ),
        icon = Icons.Default.Dashboard,
        targetDestination = DiskNavDestination.DASHBOARD
    ),
    WalkthroughStep(
        badge = lang.pick("2 · Diet", "2 · Dieta", "2 · Dieta"),
        title = lang.pick(
            "Meal Plans & Food Catalog",
            "Planes de comida y catálogo",
            "Plans d'àpats i catàleg d'aliments"
        ),
        description = lang.pick(
            "Log meals fast and stay aligned with your daily protein, carb, and fat targets.",
            "Registra tus comidas rápido y mantente alineado con tus objetivos diarios de proteínas, carbohidratos y grasas.",
            "Registra els àpats ràpidament i mantén-te alineat amb els objectius diaris de proteïnes, carbohidrats i greixos."
        ),
        tips = listOf(
            lang.pick(
                "Switch between Daily Log and Meal Plan Template modes to reuse your go-to meals.",
                "Alterna entre Comidas diarias y Plantilla de plan para reutilizar tus comidas habituales.",
                "Alterna entre Àpats diaris i Plantilla de pla per reutilitzar els teus àpats habituals."
            ),
            lang.pick(
                "Search 60+ whole foods, add custom foods, and check off meals as you eat.",
                "Busca entre más de 60 alimentos, crea alimentos propios y marca cada comida al completarla.",
                "Cerca entre més de 60 aliments, crea aliments propis i marca cada àpat quan el mengis."
            )
        ),
        icon = Icons.Default.Restaurant,
        targetDestination = DiskNavDestination.DIET
    ),
    WalkthroughStep(
        badge = lang.pick("3 · Workout", "3 · Entreno", "3 · Entrenament"),
        title = lang.pick(
            "Splits, Workouts & Auto-Resume",
            "Rutinas, calendario y recuperación",
            "Rutines, calendari i recuperació"
        ),
        description = lang.pick(
            "Build structured routines, plan multi-week splits, and track progressive overload.",
            "Crea rutinas estructuradas, planifica semanas de entrenamiento y controla la sobrecarga progresiva.",
            "Crea rutines estructurades, planifica setmanes d'entrenament i controla la sobrecàrrega progressiva."
        ),
        tips = listOf(
            lang.pick(
                "Distribute routines across Mon–Sun split weeks or launch a Quick Freestyle session.",
                "Distribuye tus rutinas de lunes a domingo en varias semanas o inicia una sesión libre rápida.",
                "Distribueix les rutines de dilluns a diumenge en diverses setmanes o inicia una sessió lliure ràpida."
            ),
            lang.pick(
                "Compare sets against your last same workout, collapse exercises to reorder them, and review post-workout summaries.",
                "Compara series con tu último entrenamiento igual, colapsa ejercicios para reordenarlos y consulta el resumen final.",
                "Compara sèries amb el darrer entrenament igual, col·lapsa exercicis per reordenar-los i revisa el resum final."
            ),
            lang.pick(
                "If the app closes mid-session, your in-progress workout resumes right where you left off.",
                "Si la app se cierra en mitad de una sesión, el entrenamiento se reanuda justo donde lo dejaste.",
                "Si l'app es tanca a mitja sessió, l'entrenament es reprèn exactament on l'havies deixat."
            )
        ),
        icon = Icons.Default.FitnessCenter,
        targetDestination = DiskNavDestination.WORKOUT
    ),
    WalkthroughStep(
        badge = "4 · AI Buddy",
        title = lang.pick(
            "Your Data-Grounded AI Coach",
            "Tu entrenador IA basado en tus datos",
            "El teu entrenador IA basat en les teves dades"
        ),
        description = lang.pick(
            "Get personalized recommendations powered by your actual weight, diet, and training logs.",
            "Recibe recomendaciones personalizadas a partir de tus registros reales de peso, dieta y entrenamiento.",
            "Rep recomanacions personalitzades a partir dels teus registres reals de pes, dieta i entrenament."
        ),
        tips = listOf(
            lang.pick(
                "Generate trajectory insights, tailored meal plans, or custom workout routines in one tap.",
                "Genera análisis de progreso, planes de dieta a medida o rutinas de fuerza en un toque.",
                "Genera anàlisis de progrés, plans de dieta a mida o rutines de força en un toc."
            ),
            lang.pick(
                "Save generated plans directly into Diet or Workout, or chat with your coach anytime.",
                "Guarda los planes generados directamente en Dieta o Entreno, o chatea con tu entrenador cuando quieras.",
                "Desa els plans generats directament a Dieta o Entrenament, o xateja amb el teu entrenador quan vulguis."
            )
        ),
        icon = Icons.Default.AutoAwesome,
        targetDestination = DiskNavDestination.AI_BUDDY
    ),
    WalkthroughStep(
        badge = lang.pick("5 · Body Weight", "5 · Peso corporal", "5 · Pes corporal"),
        title = lang.pick(
            "Weigh-Ins, Targets & Data Control",
            "Pesajes, objetivos y control total",
            "Pesatges, objectius i control total"
        ),
        description = lang.pick(
            "Track weekly weight trends, tune your metabolic profile, and stay in full control of your data.",
            "Sigue tus medias semanales de peso, ajusta tu perfil metabólico y mantén el control total de tus datos.",
            "Segueix les mitjanes setmanals de pes, ajusta el perfil metabòlic i mantén el control total de les teves dades."
        ),
        tips = listOf(
            lang.pick(
                "Log morning weigh-ins with auto-filled timestamps and review weekly rolling averages.",
                "Registra tus pesajes con hora automática y consulta las medias semanales.",
                "Registra els pesatges amb hora automàtica i consulta les mitjanes setmanals."
            ),
            lang.pick(
                "Switch languages, export to JSON/CSV, add 6 home screen widgets, or replay this walkthrough anytime from Settings.",
                "Cambia de idioma, exporta a JSON/CSV, añade 6 widgets de inicio o vuelve a ver esta guía cuando quieras.",
                "Canvia d'idioma, exporta a JSON/CSV, afegeix 6 ginys d'inici o torna a veure aquesta guia quan vulguis."
            )
        ),
        icon = Icons.Default.MonitorWeight,
        targetDestination = DiskNavDestination.BODY_WEIGHT
    )
)

@Composable
fun AppWalkthroughOverlay(
    onPreviewDestination: (DiskNavDestination) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val steps = remember(lang) { buildWalkthroughSteps(lang) }
    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[currentStepIndex]
    val isFirstStep = currentStepIndex == 0
    val isLastStep = currentStepIndex == steps.lastIndex

    LaunchedEffect(currentStepIndex) {
        onPreviewDestination(step.targetDestination)
    }

    BackHandler {
        if (currentStepIndex > 0) {
            currentStepIndex -= 1
        } else {
            onFinish()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (step.highlightRadialDisk) 0.58f else 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .safeDrawingPadding()
            .testTag("app_walkthrough_overlay")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp,
                    bottom = if (step.highlightRadialDisk) 112.dp else 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${tr("QUICK TOUR", "GUÍA RÁPIDA", "GUIA RÀPIDA")} · ${currentStepIndex + 1} / ${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("walkthrough_skip_button")
                        ) {
                            Text(
                                text = tr("Skip", "Omitir", "Omet"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        steps.indices.forEach { index ->
                            val isActive = index == currentStepIndex
                            val isPassed = index < currentStepIndex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(
                                        when {
                                            isActive -> MaterialTheme.colorScheme.primary
                                            isPassed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    AnimatedContent(
                        targetState = currentStepIndex,
                        transitionSpec = {
                            val forward = targetState >= initialState
                            (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { width ->
                                if (forward) width / 5 else -width / 5
                            }) togetherWith (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { width ->
                                if (forward) -width / 5 else width / 5
                            })
                        },
                        label = "walkthrough_step_content"
                    ) { index ->
                        val activeStep = steps[index]
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = activeStep.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeStep.badge.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = activeStep.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = activeStep.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (activeStep.highlightRadialDisk) {
                                Spacer(Modifier.height(14.dp))
                                RadialMenuPreviewStrip()
                            }

                            Spacer(Modifier.height(14.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                activeStep.tips.forEach { tip ->
                                    WalkthroughTipRow(tip = tip)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isFirstStep) {
                            OutlinedButton(
                                onClick = { currentStepIndex -= 1 },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Back", "Atrás", "Enrere"))
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) {
                                    onFinish()
                                } else {
                                    currentStepIndex += 1
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(if (isFirstStep) 1f else 1.4f)
                                .heightIn(min = 48.dp)
                                .testTag(
                                    if (isLastStep) "walkthrough_finish_button" else "walkthrough_next_button"
                                )
                        ) {
                            Text(
                                text = if (isLastStep) {
                                    tr("Start Tracking", "Empezar", "Començar")
                                } else {
                                    tr("Next", "Siguiente", "Següent")
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLastStep) {
                                    Icons.Default.Check
                                } else {
                                    Icons.AutoMirrored.Filled.ArrowForward
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (step.highlightRadialDisk) {
            RadialDiskCueBadge(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 92.dp)
            )
        }
    }
}

@Composable
private fun RadialMenuPreviewStrip() {
    val lang = LocalAppLanguage.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiskNavDestination.entries.forEach { dest ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        val isAi = dest == DiskNavDestination.AI_BUDDY
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = dest.selectedIcon,
                                    contentDescription = dest.localizedLabel(lang),
                                    tint = if (isAi) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = dest.localizedShortLabel(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkthroughTipRow(tip: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(15.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RadialDiskCueBadge(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "disk_cue_bounce")
    val bounceOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "disk_cue_offset"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 0.dp
        ) {
            Text(
                text = tr("Radial Disk Menu Below", "Menú de disco radial abajo", "Menú de disc radial a sota"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = tr("Points to bottom radial navigation disk", "Señala al menú de disco radial inferior", "Assenyala el menú de disc radial inferior"),
            tint = Color.White,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer { translationY = bounceOffset }
        )
    }
}
