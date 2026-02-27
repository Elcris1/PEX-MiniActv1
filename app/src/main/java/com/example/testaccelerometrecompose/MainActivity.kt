package com.example.testaccelerometrecompose

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.testaccelerometrecompose.ui.theme.TestAccelerometreComposeTheme
import kotlin.math.sqrt

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lightSensor: Sensor? = null

    private var lowThreshold: Float = 0.0f
    private var mediumThreshold: Float = 0.0f
    private var highThreshold: Float = 0.0f

    private var lastLightDetection: Float = 0.0f
    val lightValues = mutableStateListOf<String>()
    private var lastLightUpdate: Long = 0
    private var lastUpdate: Long = 0

    private var color : MutableState<Boolean> = mutableStateOf(false)

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        lightSensor?.let {
            lowThreshold = it.maximumRange / 3.0f
            highThreshold = it.maximumRange / 3.0f * 2
            mediumThreshold = lowThreshold + (highThreshold - lowThreshold) / 2.0f

        }

        /*
        This has to be registered in the resume
        sensorManager.registerListener(
            this,
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
            SensorManager.SENSOR_DELAY_NORMAL
        )
        */
        // register this class as a listener for the accelerometer sensor
        lastUpdate = System.currentTimeMillis()
        lastLightUpdate = lastUpdate

        enableEdgeToEdge()
        setContent {
            TestAccelerometreComposeTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    SensorsInfo(color, accelerometer, lightSensor, lightValues)
                }
            }
        }
    }

    override fun onSensorChanged(p0: SensorEvent) {
        //Check if the sensor that has changed is the accelerometer
        if (p0.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            return getAccelerometer(p0)
        }
        if (p0.sensor.type == Sensor.TYPE_LIGHT) {
            return getLightSensor(p0)
        }
    }

    override fun onAccuracyChanged(p0: Sensor?, p1: Int) {
        if (p0?.type == Sensor.TYPE_LIGHT) Toast.makeText(
            this,
            getString(R.string.changAcc, p1),
            Toast.LENGTH_SHORT
        ).show()

    }

    private fun getAccelerometer(event: SensorEvent) {
        // Adjusted threshold : 2.5 means an acceleration of 1.5 times Earth's gravity
        val accelerationThreshold = 1.5f
        val timeThreshold = 1000
        val values = event.values

        val x = values[0]
        val y = values[1]
        val z = values[2]

        // Calculation of the magnitude of the acceleration vector normalized by gravity
        val currentAcceleration = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH

        val actualTime = System.currentTimeMillis()
        if (currentAcceleration >= accelerationThreshold) {
            if (actualTime - lastUpdate < timeThreshold) {
                return
            }
            lastUpdate = actualTime
            Toast.makeText(this, R.string.shuffed, Toast.LENGTH_SHORT).show()
            color.value = !(color.value)
        }
    }

    fun getLightSensor(event: SensorEvent) {

        val timeThreshold = 1000
        val lightThreshold = 200f
        val lightValue = event.values[0]
        val increment = lightValue - lastLightDetection

        val actualTime = System.currentTimeMillis()
        if (increment >= lightThreshold || increment <= -lightThreshold) {
            if (actualTime - lastLightUpdate < timeThreshold) {
                return
            }
            lastLightUpdate = actualTime
            lastLightDetection = lightValue
            var intensity = ""
            if (lastLightDetection <= lowThreshold) {
                intensity = "LOW intensity"
            } else if (lastLightDetection >= highThreshold) {
                intensity = "HIGH intensity"
            } else {
                intensity = "MEDIUM intensity"
            }
            lightValues.add(intensity)
        }


    }

    override fun onResume() {
        //Create function onResume to properly register the accelerometer in case it exists.
        super.onResume()

        if (accelerometer != null) {
            sensorManager.registerListener(
                this,
                accelerometer,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        if(lightSensor != null) {
            sensorManager.registerListener(
                this,
                lightSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

    }
    override fun onPause() {
        // unregister listener
        super.onPause()
        sensorManager.unregisterListener(this)
    }
}

@Composable
fun SensorsInfo(color: MutableState<Boolean> , accelerometer: Sensor?, lightSensor: Sensor?, lightValues: List<String>) {
    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            colors = CardDefaults.cardColors(if (color.value) Color.Red else Color.Green),
            shape = CardDefaults.shape,
            elevation = CardDefaults.cardElevation(),
        ) {}

        Card(Modifier.weight(1f)) {

            Column (Modifier.fillMaxWidth().padding(10.dp)) {
                Text(text = "")
                Text(text = "")

                    if (accelerometer == null) {
                        Text(text = stringResource(R.string.no_accelerometer))
                    } else {
                        Text(text = stringResource(R.string.shake))
                        Text(
                            text = stringResource(
                                R.string.resolution_txt,
                                accelerometer.resolution
                            )
                        )
                        Text(text = stringResource(R.string.range_txt, accelerometer.maximumRange))
                        Text(text = stringResource(R.string.consumption_txt, accelerometer.power))
                }

            }
        }
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(Color.Yellow)
        ) {
            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                if (lightSensor == null) {
                    Text(stringResource(R.string.no_light_sensor))
                } else {
                    Text(stringResource(R.string.light_sensor, lightSensor.maximumRange))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        items(lightValues.reversed()) {value ->
                            Text("New value light sensor = $value")
                        }
                    }
                }
            }

        }

    }

}

@SuppressLint("UnrememberedMutableState")
@Preview(showBackground = true, widthDp = 360, heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SensorsInfoPreview() {
    TestAccelerometreComposeTheme {
        SensorsInfo(mutableStateOf(false), null, null, listOf())
    }
}
