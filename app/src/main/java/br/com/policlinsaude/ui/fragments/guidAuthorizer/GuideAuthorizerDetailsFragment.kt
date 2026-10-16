package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import br.com.policlinsaude.data.models.GuideAuthorizerQuestionsItemsModel
import br.com.policlinsaude.data.models.GuideAuthorizerReponsePicturesItemsModel
import br.com.policlinsaude.data.models.GuideAuthorizerResponseItemModel
import br.com.policlinsaude.data.models.GuideItemsModel
import br.com.policlinsaude.databinding.FragmentGuideAuthorizerDetailsBinding
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerActivity
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerViewModel
import br.com.policlinsaude.ui.activities.guidAuthorizer.getData
import br.com.policlinsaude.util.extensions.openBrowser
import br.com.policlinsaude.util.helpers.UiState
import org.koin.androidx.viewmodel.ext.android.sharedViewModel

/**
 * Detalhes de uma guia/solicitação.
 * Migrado de `_legacy/.../guidAuthorizer/ui/fragments/GuideAuthorizerDetailsFragment.kt`.
 */
class GuideAuthorizerDetailsFragment : Fragment() {

    private lateinit var binding: FragmentGuideAuthorizerDetailsBinding
    private val viewModel by sharedViewModel<GuideAuthorizerViewModel>()

    private val adapter by lazy { PicturesAdapter() }
    private val adapterGuide by lazy { GuideAdapter() }
    private val adapterQuestions by lazy { QuestionAndAnswerAdapter() }

    private var numberWeb: String = ""

    companion object {
        fun newInstance(numberWeb: String): GuideAuthorizerDetailsFragment =
            GuideAuthorizerDetailsFragment().apply {
                arguments = Bundle().apply { putString(ARG_NUMBER_WEB, numberWeb) }
            }

        private const val ARG_NUMBER_WEB = "numberWeb"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentGuideAuthorizerDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        numberWeb = arguments?.getString(ARG_NUMBER_WEB).orEmpty()

        (activity as GuideAuthorizerActivity).showButtonEdit(false)
        (activity as GuideAuthorizerActivity).showButtonCancel(false)
        (activity as GuideAuthorizerActivity).showBackButton {
            viewModel.isFromActivity = true
        }

        with(binding) {
            imageviewRightRequest.rotation = -90f
        }

        viewModel.onPostGuideAuthorizerDetails(numberWeb)
        viewModel.onPostGuide(numberWeb)
        viewModel.onPostGuideAuthorizerPicturesDetails(numberWeb)
        viewModel.onPostGuideQuestions(numberWeb)
        setupObservables()
    }

    @SuppressLint("SetTextI18n")
    private fun setupViews(data: GuideAuthorizerResponseItemModel?) {
        with(binding) {
            titleStatus.text = "Status da solicitação Nº WEB: ${data?.numeroWEB}"
            descriptionStatus.text = data?.statusDes
            descriptionProtocol.text = data?.protocolo
            linearRequest.setOnClickListener {
                (activity as GuideAuthorizerActivity).showProcessRequestDetail()
            }
            descriptionObservable.apply {
                text = "Observação: ${data?.observacao}"
                isVisible = !data?.observacao.isNullOrEmpty()
            }

            if (data?.protocolo.isNullOrEmpty()) {
                dividerRequest.isVisible = false
            }

            consulting.setOnClickListener {
                (activity as GuideAuthorizerActivity).showDeadlines()
            }

            resume.setOnClickListener {
                context?.openBrowser(data?.linkRelatorio.orEmpty())
            }

            if (!data?.observacao.isNullOrEmpty())
                dividerGuideAuthorization.isVisible = true

            adapter.setOnClickListener = {
                if (it?.link?.contains(".pdf") == true)
                    context?.openBrowser("https://docs.google.com/gview?embedded=true&url=${it?.link}")
                else
                    context?.openBrowser(it?.link.orEmpty())
            }
        }
    }

    private fun setupGuide(guides: MutableList<GuideItemsModel>?) {
        with(binding) {
            recyclerViewGuide.adapter = adapterGuide
            accordionGuideAuthorizer.title = "Acesse suas Guias"
            adapterGuide.update(guides)
            adapterGuide.setOnClickListener = {
                context?.openBrowser("https://docs.google.com/gview?embedded=true&url=${it?.link.orEmpty()}")
            }
        }
    }

    private fun setupPictures(sdtAutAnexos: MutableList<GuideAuthorizerReponsePicturesItemsModel>?) {
        with(binding) {
            recyclerViewPictures.adapter = adapter
            accordionPictures.title = "Anexos"
            adapter.update(sdtAutAnexos)
        }
    }

    private fun setupQuestions(sdtAutPerguntas: MutableList<GuideAuthorizerQuestionsItemsModel>?) {
        with(binding) {
            recyclerViewAsks.adapter = adapterQuestions
            adapterQuestions.update(sdtAutPerguntas)
            adapterQuestions.setOnClickListener {
                it?.let { q ->
                    viewModel.questionsAndAnswers = q
                    (activity as GuideAuthorizerActivity).showAnswerQuestions(numberWeb)
                }
            }
        }
    }

    private fun setupObservables() {
        with(viewModel) {
            guide.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Error -> hideLoading()
                    is UiState.Success -> {
                        if (!state.getData()?.sdtAutGuias.isNullOrEmpty()) {
                            setupGuide(state.getData()?.sdtAutGuias)
                            binding.dividerGuideAuthorization.isVisible = true
                        } else {
                            binding.apply {
                                accordionGuideAuthorizer.isVisible = false
                                dividerGuideAuthorization.isVisible = false
                            }
                        }
                    }
                    else -> {}
                }
            }

            details.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Success -> {
                        hideLoading()
                        setupViews(state.getData()?.sdtAutCabecalho)
                    }
                    else -> hideLoading()
                }
            }

            picturesDetails.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Success -> {
                        hideLoading()
                        if (!state.getData()?.sdtAutAnexos.isNullOrEmpty())
                            setupPictures(state.getData()?.sdtAutAnexos)
                        else
                            binding.apply {
                                accordionPictures.isVisible = false
                                dividerPictures.isVisible = false
                            }
                    }
                    else -> hideLoading()
                }
            }

            questions.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Error -> hideLoading()
                    is UiState.Success -> {
                        if (!state.getData()?.sdtAutPerguntas.isNullOrEmpty())
                            setupQuestions(state.getData()?.sdtAutPerguntas)
                        else
                            binding.apply {
                                linearQuestions.isVisible = false
                                dividerQuestions.isVisible = false
                            }
                    }
                    else -> {}
                }
            }
        }
    }

    private fun showLoading() {
        with(binding) {
            nestedScroolView.alpha = .1F
            progressBarTickets.visibility = View.VISIBLE
        }
    }

    private fun hideLoading() {
        with(binding) {
            nestedScroolView.alpha = 1F
            progressBarTickets.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.isFromActivity = true
    }
}

