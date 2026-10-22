package br.com.policlinsaude.ui.activities.medicalGuideOptions

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import br.com.policlinsaude.data.models.PresentationQualificationForFilter
import br.com.policlinsaude.databinding.ListItemInfoQualificationBinding
import br.com.policlinsaude.util.extensions.getBitmapFromImage

/**
 * Adapter dos filtros de qualificação (ícone + descrição).
 * Migrado de `_legacy/.../qualificationInfo/QualificationFilterAdapter.kt` (feature-specific).
 */
class QualificationFilterAdapter(private val qualifications: List<PresentationQualificationForFilter>) :
    RecyclerView.Adapter<QualificationFilterAdapter.QualificationViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QualificationViewHolder {
        val binding = ListItemInfoQualificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return QualificationViewHolder(binding)
    }

    override fun getItemCount(): Int = qualifications.size

    override fun onBindViewHolder(holder: QualificationViewHolder, position: Int) {
        holder.bind(qualifications[position])
    }

    inner class QualificationViewHolder(private val binding: ListItemInfoQualificationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(qualification: PresentationQualificationForFilter) {
            binding.textViewDescription.text = qualification.descricao
            try {
                binding.imageView.setImageBitmap(qualification.imgQualificacao.getBitmapFromImage())
            } catch (e: Exception) {
                // mantém padrão
            }
        }
    }
}