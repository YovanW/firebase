package kelas.paba.firebase

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.SimpleAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.registerForActivityResult
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kelas.paba.firebase.databinding.ActivityMainBinding
import com.bumptech.glide.Glide
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val db = Firebase.firestore
//    private val dataProvinsi = ArrayList<dtProvinsi>()
    var dataProvinsi: MutableList<Map<String, Any>> = ArrayList()
//    private lateinit var lvAdapter: ArrayAdapter<dtProvinsi>
    lateinit var lvAdapter: SimpleAdapter
    private val CLOUDINARY_CLOUD_NAME = "wv9qsmwb"
    private val UNSIGNED_UPLOAD_PRESET = "ml_default"
    private var selectedImageUri: Uri? = null
    private var cameraImageUri: Uri? = null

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

        val config = mapOf("cloud_name" to CLOUDINARY_CLOUD_NAME)
        MediaManager.init(this,config)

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

        binding.ivUpload.setOnClickListener {
            showImagePickDialog()
        }

        binding.simpanData.setOnClickListener {
            val provinsi = binding.etProvinsi.text.toString().trim()
            val ibukota = binding.etIbukota.text.toString().trim()
            if (provinsi.isEmpty() || ibukota.isEmpty()) {
                Log.w("Firebase", "Provinsi dan ibukota tidak boleh kosong")
                return@setOnClickListener
            }
            if (selectedImageUri != null) {
                uploadToCloudinary(selectedImageUri!!, provinsi, ibukota)
            } else {
                tambahData(provinsi, ibukota)
            }
        }
        readData()
    }

    private fun tambahData(provinsi: String, ibukota: String, imageUrl:String = "") {
        val dataBaru = dtProvinsi(provinsi, ibukota, imageUrl)
        db.collection("tbProvinsi")
            .document(dataBaru.provinsi)
            .set(dataBaru)
            .addOnSuccessListener {
                binding.etProvinsi.setText("")
                binding.etIbukota.setText("")
                binding.ivUpload.setImageResource(R.drawable.ic_launcher_background)
                selectedImageUri = null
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
                for (item in result) {
                    val dt: MutableMap<String, Any> = HashMap(3)
                    dt["provinsi"] = item.data["provinsi"]?.toString() ?: ""
                    dt["ibukota"] = item.data["ibukota"]?.toString() ?: ""
                    dt["imgLogo"] = item.data["imageurl"]?.toString() ?: ""
                    dataProvinsi.add(dt)
                }
                lvAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Log.d("Firebase", it.message.toString())
            }
    }

    private val pickImageFromGallery = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedImageUri = it
            binding.ivUpload.setImageURI(it)
        }
    }

    private val takePicture = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            selectedImageUri = cameraImageUri
            binding.ivUpload.setImageURI(cameraImageUri)
        }
    }

    private fun createImageUri(): Uri?{
        val imageFile = File(
            cacheDir,
            "temp_image_${System.currentTimeMillis()}.jpg"
        )
        return FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            imageFile
        )
    }

    private fun showImagePickDialog(){
        val options = arrayOf("Pilih dari galeri", "Ambil Foto")
        AlertDialog.Builder(this)
            .setTitle("Pilih Gambar")
            .setItems(options){
                dialod, which ->
                when(which){
                    0 -> {
                        pickImageFromGallery.launch("image/*")
                    }
                    1 -> {
                        createImageUri()?.let {
                            uri ->
                            cameraImageUri = uri
                            takePicture.launch(uri)
                        }?: run {
                            Toast.makeText(
                                this, "Gagal menyiapkan kamera",
                                Toast.LENGTH_SHORT
                            ).show()
                            Log.e("Camera,+", "createImageUri() mengembalikan null")
                        }
                    }
                }
            }.show()
    }

    private fun uploadToCloudinary(uri: Uri, provinsi: String, ibukota: String) {
        Log.d("Cloudinary", "Uploading with preset: $UNSIGNED_UPLOAD_PRESET")

        MediaManager.get().upload(uri)
            .unsigned(UNSIGNED_UPLOAD_PRESET)
            .option("folder", "cobaUpload")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {
                    Log.d("Cloudinary", "Upload started: $requestId")
                }

                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {
                }

                override fun onSuccess(requestId: String?, resultData: Map<*, *>?) {
                    val url = resultData?.get("secure_url")?.toString()
                    Log.d("Cloudinary", "Upload success: $url")
                    tambahData(provinsi, ibukota, url ?: "")
                }

                override fun onError(requestId: String?, error: ErrorInfo?) {
                    val errorMessage = error?.description ?: "Unknown error"
                    Log.e("Cloudinary", "Upload error: $errorMessage")
                    Toast.makeText(
                        this@MainActivity,
                        "Upload failed: $errorMessage",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onReschedule(requestId: String?, error: ErrorInfo?) {
                    Log.e("Cloudinary", "Upload reschedule: $requestId")
                }
            }).dispatch()
    }

}