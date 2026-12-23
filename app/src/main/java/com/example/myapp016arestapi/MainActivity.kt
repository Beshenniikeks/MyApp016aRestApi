package com.example.myapp016arestapi

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapp016arestapi.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Adresa veřejného REST API (bez registrace)
    private val apiUrl = "https://v2.jokeapi.dev/joke/Programming?safe-mode&type=twopart"

    // Naposledy stažený vtip – null, dokud se žádný nestáhne
    private var currentJoke: Joke? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnNext.setOnClickListener {
            loadJoke()
        }

        binding.btnShare.setOnClickListener {
            shareJoke()
        }

        // První vtip načteme hned po spuštění
        loadJoke()
    }

    private fun loadJoke() {
        // Coroutine běží na hlavním vlákně, takže může měnit UI
        lifecycleScope.launch {
            showLoading(true)

            try {
                // Jen stahování přepneme na vlákno pro síť (Dispatchers.IO)
                val json = withContext(Dispatchers.IO) {
                    downloadText(apiUrl)
                }
                showJoke(parseJoke(json))
            } catch (e: IOException) {
                // Není internet, vypršel čas nebo server vrátil chybu
                showError(getString(R.string.error_internet))
            } catch (e: JSONException) {
                // Odpověď přišla, ale nejsou v ní očekávaná pole
                showError(getString(R.string.error_data))
            }

            showLoading(false)
        }
    }

    // Stáhne text z adresy. Nesmí se volat z hlavního vlákna!
    private fun downloadText(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        // Když server do 10 sekund neodpoví, vyhodí se výjimka (IOException)
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000

        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Server vrátil kód ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            // Spojení zavřeme vždy, i když nastane chyba
            connection.disconnect()
        }
    }

    // Z JSON textu vytáhne pole setup a delivery
    private fun parseJoke(json: String): Joke {
        val obj = JSONObject(json)
        return Joke(
            setup = obj.getString("setup"),
            delivery = obj.getString("delivery")
        )
    }

    private fun showJoke(joke: Joke) {
        currentJoke = joke
        binding.tvSetup.text = joke.setup
        binding.tvDelivery.text = joke.delivery
    }

    private fun showError(message: String) {
        // Vtip zahodíme, aby nešlo sdílet něco, co není na obrazovce
        currentJoke = null
        binding.tvSetup.text = message
        binding.tvDelivery.text = ""
    }

    // Během stahování ukáže ProgressBar a zablokuje tlačítka
    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.INVISIBLE
        binding.btnNext.isEnabled = !loading
        binding.btnShare.isEnabled = !loading && currentJoke != null
    }

    // Implicitní intent – systém nabídne aplikace, které umí poslat text
    private fun shareJoke() {
        val joke = currentJoke ?: return

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${joke.setup}\n\n${joke.delivery}")
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_title)))
    }
}
