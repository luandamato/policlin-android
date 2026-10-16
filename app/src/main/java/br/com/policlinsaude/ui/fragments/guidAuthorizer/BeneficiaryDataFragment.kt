package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import br.com.policlinsaude.data.models.BeneficiarioModel
import br.com.policlinsaude.data.models.UserModel
import br.com.policlinsaude.databinding.FragmentBeneficiaryDataBinding
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerActivity
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerViewModel
import br.com.policlinsaude.ui.activities.guidAuthorizer.getData
import br.com.policlinsaude.util.helpers.UiState
import org.koin.androidx.viewmodel.ext.android.sharedViewModel

/**
 * Dados do beneficiário (confirmação antes da solicitação).
 * Migrado de `_legacy/.../guidAuthorizer/ui/fragments/BeneficiaryDataFragment.kt`.
 */
class BeneficiaryDataFragment : Fragment() {

    private lateinit var binding: FragmentBeneficiaryDataBinding

    private val viewModel by sharedViewModel<GuideAuthorizerViewModel>()

    companion object {
        fun newInstance(): BeneficiaryDataFragment = BeneficiaryDataFragment()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentBeneficiaryDataBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (activity as GuideAuthorizerActivity).showButtonEdit(false)
        (activity as GuideAuthorizerActivity).showButtonCancel(false)
        viewModel.onGetUser()
        setupObservables()
        setupListeners()
    }

    private fun setupListeners() {
        with(binding) {
            editTextEmail.doAfterTextChanged {
                isEnabledButton()
            }

            editTextPhoneNumber.doAfterTextChanged {
                isEnabledButton()
            }

            buttonConfirm.setOnClickListener {
                viewModel.setUserProcessRequest(
                    name = textviewInterlocutor.text.toString(),
                    phone = editTextPhoneNumber.text.toString(),
                    emailuser = editTextEmail.text.toString(),
                    semGes = if (editTextSemGest.text.isNullOrEmpty()) 0 else editTextSemGest.text.toString().toInt(),
                    pOrdem = textviewOrder.text.toString().toInt()
                )
                (activity as GuideAuthorizerActivity).onBeneficiaryDataConfirmed()
            }
        }
    }

    private fun setupViews(user: UserModel?) {
        val beneficiario = viewModel.beneficiario
        with(binding) {
            editTextEmail.setText(user?.email)
            editTextPhoneNumber.setText(user?.phone)
            textviewInterlocutor.text = user?.name
            textviewMatricula.text = beneficiario?.matricula
            textviewOrder.text = beneficiario?.ordem
            textviewName.text = beneficiario?.Nome_Beneficiario
        }
    }

    private fun setupObservables() {
        with(viewModel) {
            user.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Success -> {
                        hideLoading()
                        state.getData()?.let { data ->
                            if (viewModel.beneficiario == null || viewModel.beneficiario?.Nome_Beneficiario.isNullOrEmpty()) {
                                viewModel.beneficiario = BeneficiarioModel(
                                    data?.register!!,
                                    data?.order!!,
                                    data?.name!!
                                )
                            }
                            setupViews(data)
                        }
                    }
                    is UiState.Error -> hideLoading()
                    else -> {}
                }
            }
        }
    }

    private fun isEnabledButton() {
        binding.buttonConfirm.isEnabled =
            binding.editTextPhoneNumber.text.toString().isNotEmpty() &&
                binding.editTextEmail.text.toString().isNotEmpty()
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
}
