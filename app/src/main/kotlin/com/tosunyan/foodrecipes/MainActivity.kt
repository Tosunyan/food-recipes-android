package com.tosunyan.foodrecipes

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.tosunyan.foodrecipes.main.deeplink.DeepLinkEventsViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {

    private val deepLinkEventsViewModel: DeepLinkEventsViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setAppContent(
            deepLinkEventsViewModel = deepLinkEventsViewModel,
            hasSavedState = savedInstanceState != null,
        )
    }
}
