package com.example.britstolconnect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import com.example.britstolconnect.bins.BinsFeature
import com.example.britstolconnect.features.report.navigation.ProblemReportNavigation

private enum class AppPage {
    HOME,
    BINS,
    COMMUNITY_REPORTS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BristolConnectApp()
        }
    }
}

@Composable
private fun BristolConnectApp() {
    var currentPage by remember {
        mutableStateOf(AppPage.HOME)
    }

    when (currentPage) {
        AppPage.HOME -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "BristolConnect",
                    style = MaterialTheme.typography.headlineLarge
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("What would you like to do?")

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        currentPage = AppPage.BINS
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bin Collections")
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        currentPage = AppPage.COMMUNITY_REPORTS
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Community Reports")
                }
            }
        }

        AppPage.BINS -> {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedButton(
                    onClick = {
                        currentPage = AppPage.HOME
                    },
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text("Back to Home")
                }

                BinsFeature()
            }
        }

        AppPage.COMMUNITY_REPORTS -> {
            ProblemReportNavigation(
                onExit = {
                    currentPage = AppPage.HOME
                }
            )
        }
    }
}
