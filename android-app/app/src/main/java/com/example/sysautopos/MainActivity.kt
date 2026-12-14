package com.example.sysautopos

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sysautopos.controllers.AuthController
import com.example.sysautopos.databinding.ActivityMainBinding
import com.example.sysautopos.ui.catalogo.CatalogoFragment
import com.example.sysautopos.ui.comparador.ComparadorFragment
import com.example.sysautopos.ui.cotizador.CotizadorFragment
import com.example.sysautopos.ui.dashboard.DashboardFragment
import com.example.sysautopos.ui.inventario.InventarioFragment
import com.example.sysautopos.ui.login.LoginActivity
import com.example.sysautopos.ui.operaciones.OperacionesFragment
import com.example.sysautopos.ui.pos.PosFragment
import com.example.sysautopos.utils.SessionManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        sessionManager = SessionManager(this)
        if (!sessionManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        AuthController().setAuthToken(sessionManager.getToken())

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            binding.bottomNav.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        setupToolbar()
        setupBottomNav(savedInstanceState == null)
    }

    private fun setupToolbar() {
        binding.toolbar.title = "SysAutoPOS · AutoMotors"
        binding.toolbar.subtitle = if (sessionManager.isPublicMode()) {
            "Modo Público / Cliente"
        } else {
            "${sessionManager.getNombre()} · ${sessionManager.getRol()}"
        }
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_logout) {
                confirmLogout()
                true
            } else {
                false
            }
        }
    }

    private fun setupBottomNav(loadInitial: Boolean) {
        val menuRes = when {
            sessionManager.isPublicMode() -> R.menu.menu_public
            sessionManager.isAdmin() -> R.menu.menu_internal_admin
            else -> R.menu.menu_internal_operativo
        }
        binding.bottomNav.menu.clear()
        binding.bottomNav.inflateMenu(menuRes)

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment? = when (item.itemId) {
                R.id.nav_catalogo -> CatalogoFragment()
                R.id.nav_comparar -> ComparadorFragment()
                R.id.nav_cotizar -> CotizadorFragment()
                R.id.nav_dashboard -> DashboardFragment()
                R.id.nav_pos -> PosFragment()
                R.id.nav_inventario -> InventarioFragment()
                R.id.nav_operaciones -> OperacionesFragment()
                else -> null
            }
            if (fragment != null) {
                replaceFragment(fragment)
                true
            } else {
                false
            }
        }

        if (loadInitial) {
            val initialId = when {
                sessionManager.isPublicMode() -> R.id.nav_catalogo
                sessionManager.isAdmin() -> R.id.nav_dashboard
                else -> R.id.nav_catalogo
            }
            binding.bottomNav.selectedItemId = initialId
        }
    }

    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun navigateToCotizador(vehiculoId: String) {
        val cotizador = CotizadorFragment.newInstance(vehiculoId)
        val hasCotizarTab = binding.bottomNav.menu.findItem(R.id.nav_cotizar) != null
        if (hasCotizarTab) {
            binding.bottomNav.selectedItemId = R.id.nav_cotizar
        }
        replaceFragment(cotizador)
    }

    fun navigateToComparador() {
        val hasCompareTab = binding.bottomNav.menu.findItem(R.id.nav_comparar) != null
        if (hasCompareTab) {
            binding.bottomNav.selectedItemId = R.id.nav_comparar
        } else {
            replaceFragment(ComparadorFragment())
        }
    }

    private fun confirmLogout() {
        val title = if (sessionManager.isPublicMode()) "Salir de Modo Público" else "Cerrar Sesión"
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("¿Deseas volver a la pantalla de inicio de sesión?")
            .setPositiveButton("Sí, salir") { _, _ ->
                lifecycleScope.launch {
                    AuthController().logoutRemote()
                    sessionManager.logout()
                    startActivity(Intent(this@MainActivity, LoginActivity::class.java))
                    finish()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
