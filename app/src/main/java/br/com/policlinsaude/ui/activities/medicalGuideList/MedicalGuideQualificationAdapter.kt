package br.com.policlinsaude.ui.activities.medicalGuideList

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import br.com.policlinsaude.data.models.PresentationQualification
import br.com.policlinsaude.databinding.ListItemQualificationIconBinding
import br.com.policlinsaude.util.extensions.getBitmapFromImage

/**
 * Ícones de qualificação dentro de um card do guia médico.
 * Migrado de `_legacy/.../medicalGuideList/view/adapter/MedicalGuideQualificationAdapter.kt` (feature-specific).
 */
class MedicalGuideQualificationAdapter(private val qualifications: List<PresentationQualification>) :
    RecyclerView.Adapter<MedicalGuideQualificationAdapter.MedicalGuideQualificationViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicalGuideQualificationViewHolder {
        val binding = ListItemQualificationIconBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MedicalGuideQualificationViewHolder(binding)
    }

    override fun getItemCount(): Int = qualifications.size

    override fun onBindViewHolder(holder: MedicalGuideQualificationViewHolder, position: Int) {
        holder.bind(qualifications[position])
    }

    inner class MedicalGuideQualificationViewHolder(private val binding: ListItemQualificationIconBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(qualification: PresentationQualification) {
            try {
                binding.qualificationImageView.setImageBitmap(qualification.image.getBitmapFromImage())
            } catch (e: Exception) {
                // mantém padrão
            }
        }
    }
}