package kelas.paba.firebase

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.SimpleAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kelas.paba.firebase.databinding.ActivityMainBinding
import com.bumptech.glide.Glide

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val db = Firebase.firestore
//    private val dataProvinsi = ArrayList<dtProvinsi>()
    var dataProvinsi: MutableList<Map<String, Any>> = ArrayList()
//    private lateinit var lvAdapter: ArrayAdapter<dtProvinsi>
    lateinit var lvAdapter: SimpleAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

//        lvAdapter = ArrayAdapter(
//            this,
//            android.R.layout.simple_list_item_1,
//            dataProvinsi
//        )
//        lvAdapter = SimpleAdapter(
//            this,
//            dataProvinsi,
//            android.R.layout.simple_list_item_2,
//            arrayOf("provinsi", "ibukota"),
//            intArrayOf(android.R.id.text1, android.R.id.text2)
//        )

        lvAdapter = SimpleAdapter(
            this,
            dataProvinsi,
            R.layout.list_item_with_image,
            arrayOf<String>("imgLogo", "provinsi", "ibukota"),
            intArrayOf(R.id.imgLogo, R.id.text1, R.id.text2)
        )

        lvAdapter.setViewBinder{ view, data, _ ->
            if (view.id == R.id.imgLogo){
                val imgView = view as ImageView
                val defaultImage = R.drawable.ic_launcher_background
                if (data is String && data.isNotEmpty()){
                    Glide.with(this@MainActivity)
                        .load(data)
                        .placeholder(defaultImage)
                        .error(defaultImage)
                        .centerCrop()
                        .into(imgView)
                }else{
                    imgView.setImageResource(defaultImage)
                }
            }
            false
        }

        binding.lvData.adapter = lvAdapter

        binding.lvData.setOnItemLongClickListener { parent, view, position, id ->
//            val namaProvinsi = dataProvinsi[position]["provinsi"]
            val namaProvinsi = dataProvinsi[position]["provinsi"].toString()
            if (namaProvinsi != null){
                db.collection("tbProvinsi")
                    .document(namaProvinsi)
                    .delete()
                    .addOnSuccessListener {
                        Log.d("Firebase", "Data berhasil dihapus")
                        readData()
                    }
                    .addOnFailureListener {
                        Log.d("Firebase", it.message.toString())
                    }
            }
            true
        }

        binding.simpanData.setOnClickListener {
            val provinsi = binding.etProvinsi.text.toString().trim()
            val ibukota = binding.etIbukota.text.toString().trim()
            if (provinsi.isEmpty() || ibukota.isEmpty()) {
                Toast.makeText(this, "Isi semua data", Toast.LENGTH_SHORT).show()
            } else {
                tambahData(provinsi, ibukota)
            }
        }
        readData()
    }

    private fun tambahData(provinsi: String, ibukota: String) {
        val dataBaru = dtProvinsi(provinsi, ibukota)
        db.collection("tbProvinsi")
            .document(dataBaru.provinsi)
            .set(dataBaru)
            .addOnSuccessListener {
                binding.etProvinsi.setText("")
                binding.etIbukota.setText("")
                Toast.makeText(this, "Data berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                Log.d("Firebase", "${dataBaru.provinsi} Berhasil ditambahkan")
                readData()
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
            }
        val dt: MutableMap<String, Any> = HashMap(3)
        dt["imgLogo"] = R.drawable.ic_launcher_background
        dt["provinsi"] = provinsi
        dt["ibukota"] = ibukota
        dataProvinsi.add(dt)
    }

    private fun readData() {
        db.collection("tbProvinsi")
            .get()
            .addOnSuccessListener {
                result ->
                dataProvinsi.clear()
//                for (item in result) {
//                    val itemData = dtProvinsi(
//                        item.data["provinsi"].toString(),
//                        item.data["ibukota"].toString()
//                    )
//                    dataProvinsi.add(itemData)
//                }
                for (item in result){
                    val dt: MutableMap<String, String> = HashMap(2)
                    dt["provinsi"] = item.data["provinsi"].toString()
                    dt["ibukota"] = item.data["ibukota"].toString()
                    dataProvinsi.add(dt)
                }
                lvAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
            }
    }

}