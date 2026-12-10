package app.partners.pnsa.features.home.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.partners.pnsa.core.ui.components.PnsaScaffold
import app.partners.pnsa.core.ui.components.quietClick
import app.partners.pnsa.core.ui.theme.RepereInk
import app.partners.pnsa.core.ui.theme.RepereLavender
import app.partners.pnsa.core.ui.theme.RepereMuted
import app.partners.pnsa.resources.Res
import app.partners.pnsa.resources.logo_reperes_jeunes
import app.partners.pnsa.resources.partner_norway
import app.partners.pnsa.resources.partner_sweden
import app.partners.pnsa.resources.partner_unfpa
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun AboutScreen(onBack: () -> Unit) {
    PnsaScaffold(containerColor = Color.White) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color.White)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            RowHeader(onBack = onBack)
            Spacer(Modifier.height(16.dp))
            Image(
                painter = painterResource(Res.drawable.logo_reperes_jeunes),
                contentDescription = "Repères Jeunes",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "À propos",
                color = RepereInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            AboutParagraph(
                "Repères Jeunes a été développée pour faciliter l’accès des adolescents et des jeunes de la République démocratique du Congo aux services de santé sexuelle et reproductive adaptés à leurs besoins. Dans de nombreuses situations, les jeunes ne savent pas toujours quelles structures proposent ces services, où elles se trouvent, quels sont leurs horaires ou comment les contacter. La distance, le manque d’informations actualisées et la crainte d’un manque de confidentialité peuvent aussi rendre leur accès plus difficile.",
            )
            Spacer(Modifier.height(12.dp))
            AboutParagraph(
                "Grâce à la géolocalisation, Repère Jeunes aide les jeunes à repérer les points de services, à découvrir les prestations disponibles et à obtenir des informations pratiques sur les structures. L’application a pour objectif de les orienter vers les services appropriés et de faciliter leurs démarches pour contacter les structures et s’y rendre.",
            )
            Spacer(Modifier.height(12.dp))
            AboutParagraph(
                "Repères Jeunes est la propriété du Programme national de la santé des adolescents et jeunes (PNSA).",
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "Partenaires",
                color = RepereInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(10.dp))
            PartnerLogo(Res.drawable.partner_unfpa, "UNFPA")
            Spacer(Modifier.height(10.dp))
            PartnerLogo(Res.drawable.partner_sweden, "Suède · Sweden · Sverige")
            Spacer(Modifier.height(10.dp))
            PartnerLogo(Res.drawable.partner_norway, "Norvège")
            Spacer(Modifier.height(22.dp))
            AboutParagraph(
                "L’application Repères Jeunes a été développée pour aider les adolescents et les jeunes en République démocratique du Congo à trouver plus facilement des services de santé sexuelle et reproductive adaptés à leurs besoins. Elle vise à faciliter la recherche de structures, la consultation des informations utiles et l’orientation vers les points de services.",
            )
            Spacer(Modifier.height(12.dp))
            AboutParagraph(
                "L’application est la propriété du Programme national de la santé des adolescents et jeunes (PNSA).",
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun RowHeader(onBack: () -> Unit) {
    Surface(
        modifier = Modifier.size(38.dp).quietClick(onClick = onBack),
        shape = CircleShape,
        color = RepereLavender,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = RepereInk)
        }
    }
}

@Composable
private fun AboutParagraph(text: String) {
    Text(
        text,
        color = RepereMuted,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )
}

@Composable
private fun PartnerLogo(image: DrawableResource, description: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, RepereLavender),
    ) {
        Image(
            painter = painterResource(image),
            contentDescription = description,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}
