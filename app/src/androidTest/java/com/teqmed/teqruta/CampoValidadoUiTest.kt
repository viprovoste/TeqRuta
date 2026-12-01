package com.teqmed.teqruta

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.teqmed.teqruta.ui.components.CampoValidado
import com.teqmed.teqruta.ui.theme.TeqRutaTheme
import org.junit.Rule
import org.junit.Test

class CampoValidadoUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun campo_validado_muestra_mensaje_de_error_cuando_existe() {
        composeRule.setContent {
            TeqRutaTheme {
                CampoValidado(
                    valor = "correo_invalido",
                    onValorChange = {},
                    etiqueta = "Correo Corporativo",
                    icono = Icons.Default.Email,
                    error = "Formato de correo inválido"
                )
            }
        }

        composeRule.onNodeWithText("Correo Corporativo").assertIsDisplayed()
        composeRule.onNodeWithText("Formato de correo inválido").assertIsDisplayed()
    }
}
