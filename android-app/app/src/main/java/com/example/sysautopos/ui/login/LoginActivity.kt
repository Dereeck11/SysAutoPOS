package com.example.sysautopos.ui.login

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.sysautopos.MainActivity
import com.example.sysautopos.controllers.AuthController
import com.example.sysautopos.databinding.ActivityLoginBinding
import com.example.sysautopos.utils.FormatUtils
import com.example.sysautopos.utils.SessionManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private val authController = AuthController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.loginRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + 24,
                systemBars.top + 24,
                systemBars.right + 24,
                systemBars.bottom + 24
            )
            insets
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnPublicMode.setOnClickListener {
            sessionManager.startPublicSession()
            goToMain()
        }
    }

    private fun attemptLogin() {
        val correo = binding.etCorreo.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString()?.trim().orEmpty()

        binding.tilCorreo.error = null
        binding.tilPassword.error = null

        var hasError = false
        if (correo.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            binding.tilCorreo.error = "Ingresa un correo electrónico válido"
            hasError = true
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = "Ingresa tu contraseña"
            hasError = true
        }
        if (hasError) {
            Toast.makeText(
                this,
                "Usuario o contraseña inválidos. Completa ambos campos.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                val response = authController.login(correo, password)
                if (response.success && response.data != null) {
                    sessionManager.saveInternalSession(response.data)
                    Toast.makeText(
                        this@LoginActivity,
                        "Inicio de sesión exitoso. Bienvenido, ${response.data.nombre}",
                        Toast.LENGTH_LONG
                    ).show()
                    goToMain()
                } else {
                    val msg = response.message.ifBlank { "Usuario o contraseña incorrectos" }
                    Toast.makeText(this@LoginActivity, msg, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@LoginActivity,
                    FormatUtils.readableError(e),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
        binding.btnPublicMode.isEnabled = !loading
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
