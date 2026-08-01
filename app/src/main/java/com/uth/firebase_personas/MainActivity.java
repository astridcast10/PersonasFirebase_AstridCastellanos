package com.uth.firebase_personas;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Actividad principal con la lista de personas y acceso a creación y detalle.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivityCRUD";

    private DatabaseReference databaseReference;
    private RecyclerView recyclerViewPersonas;
    private FloatingActionButton fabAgregar;
    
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
        recyclerViewPersonas = findViewById(R.id.recyclerViewPersonas);
        fabAgregar = findViewById(R.id.fabAgregar);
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
        fabAgregar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AgregarActivity.class);
            startActivity(intent);
        });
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
                Log.e(TAG, "Error al cargar datos", error.toException());
            }
        });
    }
}
