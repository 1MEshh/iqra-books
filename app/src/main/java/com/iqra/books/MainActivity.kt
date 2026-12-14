package com.iqra.books

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iqra.books.ui.IqraApp
import com.iqra.books.viewmodel.IqraViewModel
import com.iqra.books.viewmodel.IqraViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: IqraViewModel = viewModel(
                factory = IqraViewModelFactory(applicationContext)
            )
            IqraApp(viewModel = viewModel)
        }
    }
}
