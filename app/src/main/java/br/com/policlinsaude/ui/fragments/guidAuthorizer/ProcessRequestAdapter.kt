package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import br.com.policlinsaude.data.models.PictureSave
import br.com.policlinsaude.databinding.AdapterPictureBinding

/**
 * Adapter de fotos/anexos da solicitação (remove item).
 * Migrado de `_legacy/.../guidAuthorizer/ui/adapters/ProcessRequestAdapter.kt`.
 */
class ProcessRequestAdapter(
    private var list: MutableList<PictureSave> = arrayListOf(),
    var setOnClickListener: (PictureSave) -> Unit = { },
) : RecyclerView.Adapter<ProcessRequestAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(AdapterPictureBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    @SuppressLint("NotifyDataSetChanged")
    fun update(data: MutableList<PictureSave>?) {
        list = data ?: arrayListOf()
        notifyDataSetChanged()
    }

    fun setOnClickListener(listener: (PictureSave) -> Unit) {
        setOnClickListener = listener
    }

    inner class ViewHolder(private val binding: AdapterPictureBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PictureSave) {
            with(binding) {
                imageView.setImageBitmap(item.bitmap)
                imageviewDelete.setOnClickListener {
                    setOnClickListener(item)
                }
            }
        }
    }
}
