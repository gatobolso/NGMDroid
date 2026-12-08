package com.gatobolso.ngmdroid

import android.app.Application
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.AndroidViewModel
import com.gatobolso.ngmdroid.data.NpmRepository
import com.gatobolso.ngmdroid.data.SessionPreferences
import com.gatobolso.ngmdroid.ui.NpmApp

class NpmViewModel(application: Application) : AndroidViewModel(application) {
    val repository = NpmRepository(SessionPreferences(application))
}

class MainActivity : AppCompatActivity() {
    private val viewModel: NpmViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            NpmApp(repository = viewModel.repository)
        }
    }
}
