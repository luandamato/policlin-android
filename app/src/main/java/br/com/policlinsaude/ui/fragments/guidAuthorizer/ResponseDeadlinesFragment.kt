package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import br.com.policlinsaude.databinding.FragmentConsultingBinding
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerViewModel
import br.com.policlinsaude.ui.activities.guidAuthorizer.getData
import br.com.policlinsaude.util.helpers.UiState
import org.koin.androidx.viewmodel.ext.android.sharedViewModel

/**
 * Prazos de resposta (Consultar Prazos).
 * Migrado de `_legacy/.../guidAuthorizer/ui/fragments/ResponseDeadlinesFragment.kt`.
 */
class ResponseDeadlinesFragment : Fragment() {

    private lateinit var binding: FragmentConsultingBinding
    private val viewModel by sharedViewModel<GuideAuthorizerViewModel>()
    private val adapter by lazy { AdapterConsulting() }

    companion object {
        fun newInstance(): ResponseDeadlinesFragment = ResponseDeadlinesFragment()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentConsultingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.onPostRequestDeadlines()
        setupObservables()
        setupViews()
    }

    private fun setupViews() {
        binding.recyclerview.adapter = adapter
    }

    private fun setupObservables() {
        with(viewModel) {
            deadlines.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Success -> {
                        binding.textviewDescription.text = state.getData()?.sdtAutPrazoResposta?.descricao
                        adapter.update(state.getData()?.sdtAutPrazoResposta?.prazos)
                        hideLoading()
                    }
                    is UiState.Error -> {
                        hideLoading()
                    }
                    else -> {}
                }
            }
        }
    }

    private fun showLoading() {
        with(binding) {
            linearItems.alpha = .1F
            progressBar.visibility = View.VISIBLE
        }
    }

    private fun hideLoading() {
        with(binding) {
            linearItems.alpha = 1F
            progressBar.visibility = View.GONE
        }
    }
}
