package com.uth.firebase_personas;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.uth.firebase_personas.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Actividad principal con el formulario de creación y lista de personas.
 */
public class MainActivity extends AppCompatActivity {

    private static final int PERMISO_CAMARA = 100;
    private static final int PERMISO_GALERIA = 101;
    private static final String TAG = "MainActivityCRUD";

    private DatabaseReference databaseReference;
    private String imagenBase64 = "";

    private EditText txtNombres, txtApellidos, txtCorreo, txtFecha;
    private ImageView imgPreview;
    private Button btnCamara, btnGaleria, btnGuardar, btnLimpiar;
    private RecyclerView recyclerViewPersonas;
    
    private PersonaAdapter adapter;
    private List<Personas> listaPersonas = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        databaseReference = FirebaseDatabase.getInstance().getReference("personas");

        inicializarVistas();
        configurarRecyclerView();
        configurarBotones();
        cargarPersonas();
    }

    private void inicializarVistas() {
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtCorreo = findViewById(R.id.txtCorreo);
        txtFecha = findViewById(R.id.txtFecha);
        imgPreview = findViewById(R.id.imgPreview);
        btnCamara = findViewById(R.id.btnCamara);
        btnGaleria = findViewById(R.id.btnGaleria);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnLimpiar = findViewById(R.id.btnLimpiar);
        recyclerViewPersonas = findViewById(R.id.recyclerViewPersonas);
    }

    private void configurarRecyclerView() {
        adapter = new PersonaAdapter();
        recyclerViewPersonas.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewPersonas.setAdapter(adapter);

        adapter.setOnPersonaClickListener(personaId -> {
            Intent intent = new Intent(MainActivity.this, DetalleActivity.class);
            intent.putExtra("PERSONA_ID", personaId);
            startActivity(intent);
        });
    }

    private void configurarBotones() {
        btnCamara.setOnClickListener(v -> abrirCamara());
        btnGaleria.setOnClickListener(v -> abrirGaleria());
        btnGuardar.setOnClickListener(v -> guardarPersona());
        btnLimpiar.setOnClickListener(v -> limpiarFormulario());
    }

    private void guardarPersona() {
        String nombres = txtNombres.getText().toString().trim();
        String apellidos = txtApellidos.getText().toString().trim();
        String correo = txtCorreo.getText().toString().trim();
        String fecha = txtFecha.getText().toString().trim();

        if (nombres.isEmpty() || apellidos.isEmpty() || correo.isEmpty()) {
            Toast.makeText(this, "Complete los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        String id = databaseReference.push().getKey();
        Personas persona = new Personas(id, nombres, apellidos, correo, fecha, imagenBase64);

        if (id != null) {
            databaseReference.child(id).setValue(persona)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Persona guardada exitosamente ✦", Toast.LENGTH_SHORT).show();
                    limpiarFormulario();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    private void cargarPersonas() {
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listaPersonas.clear();
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Personas persona = postSnapshot.getValue(Personas.class);
                    if (persona != null) listaPersonas.add(persona);
                }
                adapter.setListaPersonas(listaPersonas);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error", error.toException());
            }
        });
    }

    private void limpiarFormulario() {
        txtNombres.setText("");
        txtApellidos.setText("");
        txtCorreo.setText("");
        txtFecha.setText("");
        imgPreview.setImageResource(android.R.drawable.ic_menu_gallery);
        imagenBase64 = "";
    }

    // --- LÓGICA DE IMAGEN Y PERMISOS ---

    private final ActivityResultLauncher<Intent> launcherCamara = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Bundle extras = result.getData().getExtras();
                Bitmap fotoBitmap = (Bitmap) extras.get("data");
                if (fotoBitmap != null) {
                    Bitmap comprimida = comprimirImagen(fotoBitmap);
                    imgPreview.setImageBitmap(comprimida);
                    imagenBase64 = encodeImage(comprimida);
                }
            }
        }
    );

    private final ActivityResultLauncher<String> launcherGaleria = registerForActivityResult(
        new ActivityResultContracts.GetContent(),
        uri -> {
            if (uri != null) {
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                    Bitmap comprimida = comprimirImagen(bitmap);
                    imgPreview.setImageBitmap(comprimida);
                    imagenBase64 = encodeImage(comprimida);
                } catch (IOException e) {
                    Toast.makeText(this, "Error al cargar imagen", Toast.LENGTH_SHORT).show();
                }
            }
        }
    );

    private void abrirCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISO_CAMARA);
        } else {
            lanzarCamara();
        }
    }

    private void lanzarCamara() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            launcherCamara.launch(takePictureIntent);
        } else {
            Toast.makeText(this, "No se encontró aplicación de cámara", Toast.LENGTH_SHORT).show();
        }
    }

    private void abrirGaleria() {
        String permiso = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ? 
            Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permiso) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permiso}, PERMISO_GALERIA);
        } else {
            launcherGaleria.launch("image/*");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == PERMISO_CAMARA) lanzarCamara();
            else if (requestCode == PERMISO_GALERIA) launcherGaleria.launch("image/*");
        } else {
            Toast.makeText(this, "Permiso denegado", Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap comprimirImagen(Bitmap original) {
        int maxWidth = 500;
        int maxHeight = 500;
        float ratio = Math.min((float) maxWidth / original.getWidth(), (float) maxHeight / original.getHeight());
        int width = Math.round(ratio * original.getWidth());
        int height = Math.round(ratio * original.getHeight());
        return Bitmap.createScaledBitmap(original, width, height, true);
    }

    private String encodeImage(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos);
        byte[] bytes = baos.toByteArray();
        return Base64.encodeToString(bytes, Base64.DEFAULT);
    }
}
