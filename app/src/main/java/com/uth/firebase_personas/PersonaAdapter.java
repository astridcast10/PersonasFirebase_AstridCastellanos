package com.uth.firebase_personas;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.uth.firebase_personas.R;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador para la lista de personas.
 */
public class PersonaAdapter extends RecyclerView.Adapter<PersonaAdapter.ViewHolder> {

    private List<Personas> listaPersonas = new ArrayList<>();
    private OnPersonaClickListener listener;

    public interface OnPersonaClickListener {
        void onPersonaClick(String personaId);
    }

    public void setOnPersonaClickListener(OnPersonaClickListener listener) {
        this.listener = listener;
    }

    public void setListaPersonas(List<Personas> personas) {
        this.listaPersonas = personas;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_persona, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Personas persona = listaPersonas.get(position);
        holder.tvNombre.setText(persona.getNombreCompleto());
        holder.tvCorreo.setText(persona.getCorreo());
        
        String fecha = persona.getFechanac();
        if (fecha != null && fecha.length() == 8 && !fecha.contains("-")) {
            fecha = fecha.substring(0, 4) + "-" + fecha.substring(4, 6) + "-" + fecha.substring(6, 8);
        }
        holder.tvFecha.setText(fecha);

        if (persona.getFoto() != null && !persona.getFoto().isEmpty()) {
            Bitmap bitmap = decodeImage(persona.getFoto());
            if (bitmap != null) {
                holder.imgFoto.setImageBitmap(bitmap);
            } else {
                holder.imgFoto.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            holder.imgFoto.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPersonaClick(persona.getId());
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaPersonas.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgFoto;
        TextView tvNombre, tvCorreo, tvFecha;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgFoto = itemView.findViewById(R.id.imgFoto);
            tvNombre = itemView.findViewById(R.id.tvNombreCompleto);
            tvCorreo = itemView.findViewById(R.id.tvCorreo);
            tvFecha = itemView.findViewById(R.id.tvFechaNac);
        }
    }

    private Bitmap decodeImage(String base64String) {
        try {
            byte[] bytes = Base64.decode(base64String, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }
}
