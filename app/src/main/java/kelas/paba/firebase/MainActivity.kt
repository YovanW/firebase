package kelas.paba.firebase

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kelas.paba.firebase.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val db = Firebase.firestore
    private val dataProvinsi = ArrayList<dtProvinsi>()
    private lateinit var lvAdapter: ArrayAdapter<dtProvinsi>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lvAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            dataProvinsi
        )
        binding.lvData.adapter = lvAdapter

        binding.simpanData.setOnClickListener {
            val provinsi = binding.etProvinsi.text.toString().trim()
            val ibukota = binding.etIbukota.text.toString().trim()
            if (provinsi.isEmpty() || ibukota.isEmpty()) {
                Toast.makeText(this, "Isi semua data", Toast.LENGTH_SHORT).show()
            } else {
                tambahData(provinsi, ibukota)
            }
        }

    }

    private fun tambahData(provinsi: String, ibukota: String) {
        val dataBaru = dtProvinsi(provinsi, ibukota)
        db.collection("tbProvinsi")
            .add(dataBaru)
            .addOnSuccessListener {
                binding.etProvinsi.setText("")
                binding.etIbukota.setText("")
                Toast.makeText(this, "Data berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                Log.d("Firebase", "${dataBaru.provinsi} Berhasil ditambahkan")

            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
            }
    }

}