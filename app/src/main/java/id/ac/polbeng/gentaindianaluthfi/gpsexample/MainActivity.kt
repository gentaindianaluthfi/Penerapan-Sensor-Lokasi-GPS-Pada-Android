package id.ac.polbeng.gentaindianaluthfi.gpsexample

import android.Manifest
import android.content.IntentSender
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.LocationSettingsResponse
import com.google.android.gms.location.Priority
import com.google.android.gms.location.SettingsClient
import com.google.android.gms.tasks.Task
import id.ac.polbeng.gentaindianaluthfi.gpsexample.databinding.ActivityMainBinding
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationRequest: LocationRequest
    private lateinit var locationCallback: LocationCallback
    private var trackingLocation: Boolean = false
    private val TAG = "MainActivity"

    // Callback saat meminta izin lokasi
    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false)
        val coarseLocationGranted = permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)

        if (fineLocationGranted || coarseLocationGranted) {
            // Jika izin diberikan setelah tombol diklik, langsung jalankan update
            Toast.makeText(this, "Izin lokasi diberikan!", Toast.LENGTH_SHORT).show()
            executeLocationToggle()
        } else {
            Toast.makeText(this, "Aplikasi membutuhkan izin lokasi untuk berfungsi.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvLocation.text = ""
        binding.tvLocation.movementMethod = ScrollingMovementMethod()

        // REVISI UTAMA: Pastikan tombol selalu bisa diklik di awal agar user bisa memicu dialog izin
        binding.btnUpdate.isEnabled = true

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Setup LocationRequest modern
        locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, TimeUnit.SECONDS.toMillis(20))
            .setMinUpdateIntervalMillis(TimeUnit.SECONDS.toMillis(10))
            .setMaxUpdateDelayMillis(TimeUnit.SECONDS.toMillis(40))
            .build()

        // Setup Callback penerima koordinat GPS
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                if (locationResult.locations.isNotEmpty()) {
                    val location = locationResult.lastLocation
                    if (location != null) {
                        val latitude = location.latitude.toString()
                        val longitude = location.longitude.toString()
                        logResultsToScreen("$latitude, $longitude")
                    }
                }
            }
        }

        val builder = LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
        val client: SettingsClient = LocationServices.getSettingsClient(this)
        val task: Task<LocationSettingsResponse> = client.checkLocationSettings(builder.build())

        task.addOnFailureListener { exception ->
            if (exception is ResolvableApiException) {
                try {
                    exception.startResolutionForResult(this@MainActivity, 100)
                } catch (sendEx: IntentSender.SendIntentException) {
                    Log.e(TAG, "Error opening location dialog: ${sendEx.message}")
                }
            }
        }

        // Tampilkan lokasi terakhir jika izin sudah pernah ada sebelumnya
        if (checkLocationPermissions()) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                if (location != null) {
                    logResultsToScreen("${location.latitude}, ${location.longitude}")
                } else {
                    logResultsToScreen("null, null")
                }
            }
        }

        // Ketika tombol diklik
        binding.btnUpdate.setOnClickListener {
            if (checkLocationPermissions()) {
                // Jika sudah punya izin, langsung jalankan fungsi On/Off ganti lokasi
                executeLocationToggle()
            } else {
                // Jika belum punya izin, pancing dialog permission sistem muncul
                locationPermissionRequest.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    // Fungsi pembantu untuk cek status izin secara berkala
    private fun checkLocationPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    // Logika utama saklar Start/Stop lokasi
    private fun executeLocationToggle() {
        if (!trackingLocation) {
            startLocationUpdates()
            trackingLocation = true
        } else {
            stopLocationUpdates()
            trackingLocation = false
        }
        updateButtonState(trackingLocation)
    }

    private fun logResultsToScreen(output: String) {
        val outputWithPreviousLogs = "$output\n${binding.tvLocation.text}"
        binding.tvLocation.text = outputWithPreviousLogs
    }

    private fun updateButtonState(trackingLocation: Boolean) {
        if (trackingLocation) {
            binding.btnUpdate.text = getString(R.string.stop_update)
        } else {
            binding.btnUpdate.text = getString(R.string.start_update)
        }
    }

    private fun startLocationUpdates() {
        if (!checkLocationPermissions()) return

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            Log.d(TAG, "Request Location Updates")
        } catch (unlikely: SecurityException) {
            Log.e(TAG, "Lost location permission. Could not request updates. $unlikely")
        }
    }

    private fun stopLocationUpdates() {
        if (::locationCallback.isInitialized) {
            val removeTask = fusedLocationClient.removeLocationUpdates(locationCallback)
            removeTask.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Location Callback removed.")
                } else {
                    Log.d(TAG, "Failed to remove Location Callback.")
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (trackingLocation) {
            stopLocationUpdates()
        }
    }
}