package com.uth.firebase_personas;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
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

import com.uth.firebase_personas.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Actividad para ver detalle, actualizar y eliminar una persona.
 */
public class DetalleActivity extends AppCompatActivity {

    private static final int PERMISO_CAMARA = 100;
    private static final int PERMISO_GALERIA = 101;

    private String personaId;
    private DatabaseReference databaseReference;
    private String imagenBase64 = "";
    private String fotoExistente = "";

    private ImageView imgFotoDetalle, imgPreviewCambio;
    private EditText etNombres, etApellidos, etCorreo, etFechaNac;
    private Button btnCamaraDetalle, btnGaleriaDetalle, btnActualizar, btnEliminar, btnVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle);

        personaId = getIntent().getStringExtra("PERSONA_ID");
        if (personaId == null) {
            finish();
            return;
        }

        databaseReference = FirebaseDatabase.getInstance().getReference("personas").child(personaId);

        inicializarVistas();
        cargarDetalle();
        configurarBotones();
    }

    private void inicializarVistas() {
        imgFotoDetalle = findViewById(R.id.imgFotoDetalle);
        imgPreviewCambio = findViewById(R.id.imgPreviewCambio);
        etNombres = findViewById(R.id.etNombres);
        etApellidos = findViewById(R.id.etApellidos);
        etCorreo = findViewById(R.id.etCorreo);
        etFechaNac = findViewById(R.id.etFechaNac);
        btnCamaraDetalle = findViewById(R.id.btnCamaraDetalle);
        btnGaleriaDetalle = findViewById(R.id.btnGaleriaDetalle);
        btnActualizar = findViewById(R.id.btnActualizar);
        btnEliminar = findViewById(R.id.btnEliminar);
        btnVolver = findViewById(R.id.btnVolver);
    }

    private void configurarBotones() {
        btnCamaraDetalle.setOnClickListener(v -> abrirCamara());
        btnGaleriaDetalle.setOnClickListener(v -> abrirGaleria());
        btnActualizar.setOnClickListener(v -> actualizarPersona());
        btnEliminar.setOnClickListener(v -> eliminarPersona());
        btnVolver.setOnClickListener(v -> finish());

        etFechaNac.addTextChangedListener(new TextWatcher() {
            private int prevLength = 0;
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                prevLength = s.length();
            }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                int length = s.length();
                if ((prevLength < length) && (length == 4 || length == 7)) {
                    s.append("-");
                }
            }
        });
    }

    private void cargarDetalle() {
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Personas persona = snapshot.getValue(Personas.class);
                if (persona != null) {
                    etNombres.setText(persona.getNombres());
                    etApellidos.setText(persona.getApellidos());
                    etCorreo.setText(persona.getCorreo());
                    etFechaNac.setText(persona.getFechanac());
                    fotoExistente = persona.getFoto();
                    if (fotoExistente != null && !fotoExistente.isEmpty()) {
                        imgFotoDetalle.setImageBitmap(decodeImage(fotoExistente));
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(DetalleActivity.this, "Error al cargar datos", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void actualizarPersona() {
        String nombres = etNombres.getText().toString().trim();
        String apellidos = etApellidos.getText().toString().trim();
        String correo = etCorreo.getText().toString().trim();
        String fecha = etFechaNac.getText().toString().trim();

        if (nombres.isEmpty() || apellidos.isEmpty() || correo.isEmpty()) {
            Toast.makeText(this, "Complete los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        String fotoAGuardar = (imagenBase64 != null && !imagenBase64.isEmpty()) ? imagenBase64 : fotoExistente;
        Personas personaActualizada = new Personas(personaId, nombres, apellidos, correo, fecha, fotoAGuardar);

        databaseReference.setValue(personaActualizada).addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Persona actualizada ✎", Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Error al actualizar", Toast.LENGTH_SHORT).show();
        });
    }

    private void eliminarPersona() {
        databaseReference.removeValue().addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Persona eliminada ✖", Toast.LENGTH_SHORT).show();
            finish();
        });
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
                    imgPreviewCambio.setImageBitmap(comprimida);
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
                    imgPreviewCambio.setImageBitmap(comprimida);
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

    private Bitmap decodeImage(String base64String) {
        if (base64String == null || base64String.isEmpty()) return null;
        try {
            byte[] bytes = Base64.decode(base64String, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }
}
