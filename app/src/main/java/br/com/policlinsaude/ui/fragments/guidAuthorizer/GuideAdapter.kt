package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import br.com.policlinsaude.data.models.GuideItemsModel
import br.com.policlinsaude.databinding.AdapterGuideBinding
import br.com.policlinsaude.util.extensions.toDDMMYYYY

/**
 * Adapter de guias (Acesse suas Guias).
 * Migrado de `_legacy/.../guidAuthorizer/ui/adapters/GuideAdapter.kt`.
 */
@SuppressLint("NotifyDataSetChanged", "SetTextI18n")
class GuideAdapter(
    private var list: MutableList<GuideItemsModel> = arrayListOf(),
    var setOnClickListener: (GuideItemsModel?) -> Unit? = { },
) : RecyclerView.Adapter<GuideAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(AdapterGuideBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    fun update(data: MutableList<GuideItemsModel>?) {
        list = data ?: arrayListOf()
        notifyDataSetChanged()
    }

    inner class ViewHolder(private val binding: AdapterGuideBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: GuideItemsModel) {
            with(binding) {
                textviewName.text = item.nome
                textviewDate.text = item.data?.toDDMMYYYY()
                root.setOnClickListener {
                    setOnClickListener(item)
                }
            }
        }
    }
}
