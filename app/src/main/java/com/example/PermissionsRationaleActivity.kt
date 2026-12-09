package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguageStore
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.IronMetricTheme

/**
 * Displayed when the user taps IronMetric's privacy policy link inside Android Health Connect.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val lang = AppLanguageStore.getSelectedLanguage(this)
        setContent {
            CompositionLocalProvider(LocalAppLanguage provides lang) {
                IronMetricTheme {
                    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = tr(
                                    "STRATA & Health Connect",
                                    "STRATA y Health Connect",
                                    "STRATA i Health Connect"
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = tr(
                                            "Why STRATA Requests Steps Access",
                                            "Por qué STRATA solicita acceso a los pasos",
                                            "Per què STRATA sol·licita accés als passos"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tr(
                                            "STRATA reads your aggregated daily step count from Health Connect (such as steps synced from Samsung Health, Google Fit, or your phone's step sensor) so your Daily Steps card and 7-day compliance dashboard stay automatically up to date throughout the day.",
                                            "STRATA lee el recuento diario agregado de pasos desde Health Connect (como los pasos sincronizados desde Samsung Health, Google Fit o el sensor del teléfono) para mantener actualizados tu tarjeta de Pasos diarios y el panel de cumplimiento de 7 días durante toda la jornada.",
                                            "STRATA llegeix el recompte diari agregat de passos des de Health Connect (com ara passos sincronitzats des de Samsung Health, Google Fit o el sensor del telèfon) per mantenir actualitzats la targeta de Passos diaris i el tauler de compliment de 7 dies al llarg del dia."
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = tr(
                                            "How Your Data Is Handled",
                                            "Cómo gestionamos tus datos",
                                            "Com gestionem les teves dades"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tr(
                                            "• Read-only access: STRATA only requests permission to read Steps.\n" +
                                                "• Daily reset: Each day's step count is read strictly from 00:00 local time so counts reset cleanly every new day.\n" +
                                                "• Private to your account: Synced daily totals are stored only in your private STRATA account and are never sold or shared with advertisers.\n" +
                                                "• Full control: You can revoke Health Connect access at any time, export your data (JSON/CSV), or permanently delete your account inside Profile Settings.",
                                            "• Acceso de solo lectura: STRATA únicamente solicita permiso para leer pasos.\n" +
                                                "• Reinicio diario: los pasos de cada día se leen desde las 00:00 hora local para reiniciarse limpiamente cada jornada.\n" +
                                                "• Privado en tu cuenta: los totales diarios se guardan solo en tu cuenta privada de STRATA y nunca se venden ni comparten con anunciantes.\n" +
                                                "• Control total: puedes revocar el acceso a Health Connect en cualquier momento, exportar tus datos (JSON/CSV) o eliminar tu cuenta definitivamente desde el perfil.",
                                            "• Accés de només lectura: STRATA només sol·licita permís per llegir passos.\n" +
                                                "• Reinici diari: els passos de cada dia es llegeixen des de les 00:00 hora local perquè el comptador es reiniciï cada nou dia.\n" +
                                                "• Privat al teu compte: els totals diaris es desen només al teu compte privat de STRATA i mai no es venen ni es comparteixen amb anunciants.\n" +
                                                "• Control total: pots revocar l'accés a Health Connect en qualsevol moment, exportar les teves dades (JSON/CSV) o eliminar el compte definitivament des del perfil."
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { finish() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(tr("Close", "Cerrar", "Tanca"))
                            }
                        }
                    }
                }
            }
        }
    }
}
