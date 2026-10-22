package br.com.policlinsaude.ui.activities.medicalGuideList

import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import br.com.policlinsaude.R
import br.com.policlinsaude.data.models.PresentationEstablishment
import br.com.policlinsaude.data.models.PresentationQualification
import br.com.policlinsaude.databinding.CustomViewInfoMedicalGuideListBinding
import br.com.policlinsaude.databinding.ListItemInfoQualificationBinding
import br.com.policlinsaude.databinding.ListItemMedicalGuideAndreBinding
import br.com.policlinsaude.util.extensions.getBitmapFromImage
import br.com.policlinsaude.util.extensions.openBrowser
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent

/**
 * Adapter da lista do Guia Médico.
 *
 * Migrado de `_legacy/.../medicalGuideList/view/adapter/MedicalGuideListAdapter.kt`:
 * itens de estabelecimento (`list_item_medical_guide_andre.xml`) + rodapé com a
 * legenda de qualificações (`custom_view_info_medical_guide_list.xml`).
 */
class MedicalGuideListAdapter(
    private val onItemClickListener: OnItemClickListener
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<PresentationEstablishment>()
    private val qualifications = mutableListOf<PresentationQualification>()

    override fun getItemCount(): Int = items.size + 1

    override fun getItemViewType(position: Int): Int =
        if (position < items.size) TYPE_ITEM else TYPE_QUALIFICATION

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        if (viewType == TYPE_ITEM) {
            MedicalGuideListViewHolder(
                ListItemMedicalGuideAndreBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        } else {
            MedicalGuideListFooterViewHolder(
                CustomViewInfoMedicalGuideListBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is MedicalGuideListViewHolder -> holder.format(items[position])
            is MedicalGuideListFooterViewHolder -> holder.format(qualifications)
        }
    }

    fun setEstablishments(list: List<PresentationEstablishment>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    fun setQualificationsList(list: List<PresentationQualification>) {
        qualifications.clear()
        qualifications.addAll(list)
        notifyDataSetChanged()
    }


    inner class MedicalGuideListFooterViewHolder(
        private val binding: CustomViewInfoMedicalGuideListBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun format(qualifications: List<PresentationQualification>) {
            binding.recyclerView.layoutManager = LinearLayoutManager(binding.recyclerView.context)
            binding.recyclerView.adapter = QualificationLegendAdapter(qualifications)

            binding.infoTextView.setOnClickListener {
                binding.root.context.openBrowser(binding.root.context.getString(R.string.url_custom_infos))
            }
            binding.infoTextView.setText(
                Html.fromHtml(binding.root.context.getString(R.string.msg_information_about_icon_and_qualification_and_link)),
                TextView.BufferType.SPANNABLE
            )
        }
    }

    inner class MedicalGuideListViewHolder(
        private val binding: ListItemMedicalGuideAndreBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun format(establishment: PresentationEstablishment) {
            val flexBoxLayoutManager = FlexboxLayoutManager(itemView.context)
            flexBoxLayoutManager.flexDirection = FlexDirection.ROW
            flexBoxLayoutManager.flexWrap = FlexWrap.WRAP
            flexBoxLayoutManager.justifyContent = JustifyContent.FLEX_START
            binding.qualificationsRecyclerView.adapter = MedicalGuideQualificationAdapter(establishment.qualifications)
            binding.qualificationsRecyclerView.layoutManager = flexBoxLayoutManager

            binding.textViewName.text = establishment.title
            binding.textViewSubtitle.text = establishment.subTitle

            binding.textViewPlano.text = establishment.planNameV4
            binding.textViewPlano.visibility = if (establishment.showPlansV4 == 0) View.GONE else View.VISIBLE

            binding.textViewCidade.text = establishment.cityV4
            binding.textViewCidade.visibility = if (establishment.showCityV4 == 0) View.GONE else View.VISIBLE

            binding.textViewServiooTipo.text = establishment.serviceTypeV4
            binding.textViewServiooTipo.visibility = if (establishment.showServiceTypesV4 == 0) View.GONE else View.VISIBLE

            binding.textViewEspecialidade.text = establishment.especialityNameV4
            binding.textViewEspecialidade.visibility = if (establishment.showEspecialityV4 == 0) View.GONE else View.VISIBLE

            itemView.context.let {
                binding.textViewTypeEstablishment.text = it.getString(R.string.msg_type_establishment, establishment.type)
                binding.textViewSpeciality.text = it.getString(R.string.msg_speciality, establishment.speciality)
                binding.textViewAddress.text = it.getString(
                    R.string.msg_address_format,
                    establishment.publicPlace,
                    establishment.number,
                    establishment.complement,
                    establishment.neighborhood,
                    establishment.zipCode,
                    establishment.city,
                    establishment.state
                )
                binding.textViewDistance.text =
                    if (establishment.distance == 0.0) "-"
                    else it.getString(R.string.text_distance, establishment.distance)
            }
            binding.textViewPhoneOne.text = establishment.phoneOne
            binding.textViewPhoneTwo.text = establishment.phoneTwo
            binding.textViewPhoneOne.visibility = if (establishment.phoneOne.isEmpty()) View.GONE else View.VISIBLE
            binding.textViewPhoneTwo.visibility = if (establishment.phoneTwo.isEmpty()) View.GONE else View.VISIBLE
            binding.iconWhatsAppPhoneOne.visibility =
                if (establishment.typePhoneOne == "2") View.VISIBLE else View.GONE
            binding.iconWhatsAppPhoneTwo.visibility =
                if (establishment.typePhoneTwo == "2") View.VISIBLE else View.GONE
            binding.establishmentContainer.setOnClickListener {
                onItemClickListener.onItemClick(establishment)
            }
        }
    }

    /** Legenda das qualificações no rodapé (mesmo padrão já usado por Units/OwnNetwork). */
    private class QualificationLegendAdapter(
        private val list: List<PresentationQualification>
    ) : RecyclerView.Adapter<QualificationLegendAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(
                ListItemInfoQualificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.binding.textViewDescription.text = list[position].description
            try {
                holder.binding.imageView.setImageBitmap(list[position].image.getBitmapFromImage())
            } catch (e: Exception) {
                // mantém padrão
            }
        }

        override fun getItemCount(): Int = list.size

        class ViewHolder(val binding: ListItemInfoQualificationBinding) :
            RecyclerView.ViewHolder(binding.root)
    }

    interface OnItemClickListener {
        fun onItemClick(establishment: PresentationEstablishment)
    }

    private companion object {
        const val TYPE_ITEM = 0
        const val TYPE_QUALIFICATION = 1
    }
}
