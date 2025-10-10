package com.sobuu.ghostpoll

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val client = PollClient(OkHttp.create())
            val scope = rememberCoroutineScope()
            var polls by remember { mutableStateOf(listOf<Poll>()) }

            LaunchedEffect(Unit) {
                polls = client.fetchPolls()
            }

            Column(modifier = Modifier.padding(16.dp)) {
                polls.forEach { poll ->
                    Text(poll.question, style = MaterialTheme.typography.titleLarge)
                    poll.options.forEach { option ->
                        Button(
                            onClick = {
                                scope.launch {
                                    client.submitResponse(poll.id, option)
                                }
                            },
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Text(option)
                        }
                    }
                }
            }
        }
    }
}
