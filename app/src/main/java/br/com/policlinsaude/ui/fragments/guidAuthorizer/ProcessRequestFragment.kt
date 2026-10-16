package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import br.com.policlinsaude.data.models.CityModel
import br.com.policlinsaude.databinding.FragmentProcessRequestBinding
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerActivity
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerViewModel
import br.com.policlinsaude.ui.activities.guidAuthorizer.getData
import br.com.policlinsaude.ui.dialogs.BottomSheetCommon
import br.com.policlinsaude.ui.dialogs.DialogHelper
import br.com.policlinsaude.util.extensions.toDDMMYYYY
import br.com.policlinsaude.util.helpers.PhotoPickerHelper
import br.com.policlinsaude.util.helpers.UiState
import org.koin.androidx.viewmodel.ext.android.sharedViewModel
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Calendar

/**
 * Solicitação de exame e procedimentos (formulário).
 * Migrado de `_legacy/.../guidAuthorizer/ui/fragments/ProcessRequestFragment.kt`.
 * O chooser de foto/galeria foi mantido na UI (mesmo comportamento do legado).
 */
class ProcessRequestFragment : Fragment() {

    private lateinit var binding: FragmentProcessRequestBinding

    private val viewModel by sharedViewModel<GuideAuthorizerViewModel>()

    private val adapter by lazy { ProcessRequestAdapter() }

    private lateinit var imagePickerHelper: PhotoPickerHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        imagePickerHelper = PhotoPickerHelper(
            fragment = this,
            onImageSelected = { bitmap, file ->
                handleImage(file, bitmap)
            },
            onError = {
                messageError("Não foi possível selecionar a imagem.")
            }
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentProcessRequestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.onGetCities()
        viewModel.processInialized = true

        setupViews()
        setupListeners()
        setupObservables()
        verifyButtonEnabled()
    }

    override fun onResume() {
        super.onResume()
        setupViews()
    }

    @SuppressLint("SetTextI18n")
    private fun setupViews() {
        with(binding) {
            recyclerViewIncomeTax.adapter = adapter

            viewModel.processRequestModel.sdtAutCabecalho.let {
                textviewName.apply {
                    text = "${viewModel.beneficiario?.matricula} " +
                            "${viewModel.beneficiario?.ordem} " +
                            "${viewModel.beneficiario?.Nome_Beneficiario}"

                    isVisible = it.interlocutor.isNotEmpty()
                }

                serviceLocationInclude.apply {
                    textviewSchedule.text = it.agendado

                    textviewServiceData.apply {
                        text = it.dataAtendimento.toDDMMYYYY()
                        isEnabled = it.agendado.lowercase() != "não"
                    }

                    textviewCitySelected.text = it.cidadeDes
                    linearOtherCity.isVisible =
                        it.cidadeDes.lowercase().contains("outra")

                    editCidade.setText(it.cidadeAtendimento)
                    editServiceLocation.setText(it.prestador)
                }
            }
        }

        (activity as GuideAuthorizerActivity).showButtonEdit(false)
        (activity as GuideAuthorizerActivity).showButtonCancel(false)

        activity?.onBackPressedDispatcher?.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    onBack()
                }
            }
        )
    }

    private fun setupListeners() {
        with(binding) {

            linearBeneficiaryData.setOnClickListener {
                if (viewModel.isListBeneficiaryEnable()) {
                    viewModel.dependets.let {
                        if (
                            !it.value?.getData()?.listaBeneficiario.isNullOrEmpty() &&
                            it.value?.getData()?.listaBeneficiario?.size!! > 1
                        ) {
                            (activity as GuideAuthorizerActivity).showBeneficiaryList()
                        } else {
                            (activity as GuideAuthorizerActivity).showBeneficiaryData()
                        }
                    }
                } else {
                    (activity as GuideAuthorizerActivity).showBeneficiaryData()
                }
            }

            buttonPicture.setOnClickListener {
                bottomSheetPicture()
            }

            adapter.setOnClickListener {
                viewModel.attachmentResponse.remove(it)
                adapter.update(viewModel.attachmentResponse)
                verifyButtonEnabled()
            }

            serviceLocationInclude.apply {

                textviewSchedule.setOnClickListener {
                    bottomSheetSchedule()
                }

                textviewServiceData.setOnClickListener {
                    showDatePicker()
                }

                textviewCitySelected.setOnClickListener {
                    bottomSheetCities(
                        viewModel.cities.value?.getData()?.sdtAutCidades
                    )
                }

                editServiceLocation.doAfterTextChanged {
                    viewModel.setLocationService(it?.toString().orEmpty())
                    verifyButtonEnabled()
                }

                editCidade.doAfterTextChanged {
                    viewModel.setCityDesc(it?.toString().orEmpty())
                    verifyButtonEnabled()
                }
            }

            consulting.setOnClickListener {
                (activity as GuideAuthorizerActivity).showDeadlines()
            }

            buttonProcessRequest.setOnClickListener {
                viewModel.onPostRequestGuideAuthorizer()
                viewModel.clearUserAll()
            }
        }
    }

    private fun setupObservables() {
        with(viewModel) {

            authorizer.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Success -> {
                        viewModel.onPostRequestGuideAuthorizerPhotos(
                            state.getData()
                                ?.sdtAutCabecalho
                                ?.numeroWEB
                                .orEmpty()
                        )
                    }
                    is UiState.Error -> {
                        hideLoading()
                        // Comportamento do legado: em falha o body não é exposto (mensagem vazia).
                        messageError("")
                    }
                    else -> {}
                }
            }

            photosResponse.observe(viewLifecycleOwner) { state ->
                when (state) {
                    UiState.Loading -> showLoading()
                    is UiState.Success -> {
                        hideLoading()

                        if (state.getData()?.codAcao == 1) {
                            viewModel.fotos = arrayListOf()
                            messageSuccess()
                        } else {
                            messageError(state.getData()?.msgExterna.orEmpty())
                        }
                    }
                    else -> {
                        hideLoading()
                        // Comportamento do legado: estados sem dados (vazio/falha) mostram erro de anexos.
                        messageErrorAttachment()
                    }
                }
            }
        }
    }


    /**
     * O BottomSheet continua sendo usado apenas para escolher a origem.
     * A abertura de câmera/galeria e permissões ficam delegadas ao [PhotoPickerHelper]
     * (mesmo comportamento do legado).
     */
    private fun bottomSheetPicture() {
        BottomSheetCommon().apply {
            list = mutableListOf(
                ProcessRequestFragment.TAKE_PICTURE,
                ProcessRequestFragment.GALLERY,
                ProcessRequestFragment.CANCEL
            )
            onItemSelected = { item ->
                when (item) {
                    ProcessRequestFragment.TAKE_PICTURE -> {
                        imagePickerHelper.open(PhotoPickerHelper.Mode.CAMERA)
                    }
                    ProcessRequestFragment.GALLERY -> {
                        imagePickerHelper.open(PhotoPickerHelper.Mode.GALLERY)
                    }
                }
                dismissAllowingStateLoss()
            }
            isVisibleClearFilter = false
            isVisibleButtonApply = false
        }.show(childFragmentManager, BOTTOM_SHEET_TAG)
    }

    private fun handleImage(file: File, bitmap: Bitmap) {
        viewModel.attachmentResponse.add(
            viewModel.attachmentResponseJPG(
                bitmap = bitmap,
                format = ".jpeg",
                file = file
            )
        )

        adapter.update(viewModel.attachmentResponse)
        verifyButtonEnabled()
    }

    private fun bottomSheetSchedule() {
        BottomSheetCommon(
            title = "Selecione se já agendou a consulta ou não",
            list = arrayListOf("Sim", "Não"),
            buttonTitle = "Confirmar",
            buttonCancel = "Cancelar",
            onClickListenerNext = { item ->

                item?.let {
                    with(binding.serviceLocationInclude) {

                        textviewSchedule.text = it

                        textviewServiceData.apply {
                            isEnabled = it.lowercase() != "não"

                            if (it.lowercase() == "não") {
                                text = ""
                                viewModel.setDataService("")
                            }
                        }

                        viewModel.setSchedule(it)
                    }
                }

                verifyButtonEnabled()
            },
            onClickListenerClean = {}
        ).show(
            childFragmentManager,
            BOTTOM_SHEET_TAG
        )
    }

    private fun bottomSheetCities(cities: MutableList<CityModel>?) {
        BottomSheetCommon(
            title = "Selecione a cidade",
            description = "ao selecionar Outra irá abrir um campo para ser preenchido com o nome da cidade",
            list = cities
                ?.map { it.descricao }
                ?.toMutableList()
                ?: arrayListOf(),
            buttonTitle = "Confirmar",
            buttonCancel = "Cancelar",
            onClickListenerNext = { item ->

                item?.let {
                    binding.serviceLocationInclude.textviewCitySelected.text = it

                    binding.serviceLocationInclude.linearOtherCity.isVisible =
                        it.lowercase().contains("outra")

                    viewModel.setCity(it)
                }

                verifyButtonEnabled()
            },
            onClickListenerClean = {}
        ).show(
            childFragmentManager,
            BOTTOM_SHEET_TAG
        )
    }

    @SuppressLint("SetTextI18n")
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        val listener = DatePickerDialog.OnDateSetListener { _, year, month, day ->

            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, day)

            binding.serviceLocationInclude.textviewServiceData.text =
                "$day/${month + 1}/$year"

            viewModel.setDataService(
                "$year-${month + 1}-$day"
            )

            verifyButtonEnabled()
        }

        DatePickerDialog(
            requireContext(),
            listener,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showLoading() {
        with(binding) {
            nestedScroolView.alpha = .1F
            progressBar.visibility = View.VISIBLE
        }
    }

    private fun hideLoading() {
        with(binding) {
            nestedScroolView.alpha = 1F
            progressBar.visibility = View.GONE
        }
    }


    private fun fileFromContentUri(contentUri: Uri): File {
        val fileExtension = getFileExtension(contentUri)
        val fileName = "temp_file" +
                if (fileExtension != null) ".$fileExtension" else ""

        val tempFile = File(
            requireContext().cacheDir,
            fileName
        )

        tempFile.createNewFile()

        try {
            FileOutputStream(tempFile).use { outputStream ->

                requireContext()
                    .contentResolver
                    .openInputStream(contentUri)
                    ?.use { inputStream ->

                        copy(
                            inputStream,
                            outputStream
                        )
                    }

                outputStream.flush()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return tempFile
    }

    private fun getFileExtension(uri: Uri): String? {
        val fileType = requireContext()
            .contentResolver
            .getType(uri)

        return MimeTypeMap
            .getSingleton()
            .getExtensionFromMimeType(fileType)
    }

    @Throws(IOException::class)
    private fun copy(
        source: InputStream,
        target: OutputStream
    ) {
        val buffer = ByteArray(8192)

        while (true) {
            val length = source.read(buffer)

            if (length <= 0) break

            target.write(buffer, 0, length)
        }
    }

    private fun generateImageFromPdf(pdfUri: Uri): Bitmap? {
        val fileDescriptor = requireContext().contentResolver.openFileDescriptor(pdfUri, "r") ?: return null

        return try {
            PdfRenderer(fileDescriptor).use { renderer ->
                if (renderer.pageCount == 0) return null

                val page = renderer.openPage(0)
                val bitmap = Bitmap.createBitmap(
                    page.width,
                    page.height,
                    Bitmap.Config.ARGB_8888
                )

                page.render(
                    bitmap,
                    null,
                    null,
                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                )
                page.close()

                bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            fileDescriptor.close()
        }
    }

    private fun messageSuccess() {
        DialogHelper.showDialog(
            requireContext(),
            "Sucesso!",
            "Autorizador de Guia foi enviado com sucesso",
            messagePositiveButton = "Voltar",
            listenerPositiveButton = {
                onBack()
            }
        )
    }

    private fun messageError(message: String) {
        DialogHelper.showErrorDialog(
            requireContext(),
            message
        )
    }

    private fun messageErrorAttachment() {
        DialogHelper.showDialog(
            requireContext(),
            "Error!",
            "Ocorreu erro ao enviar os Anexos.",
            messagePositiveButton = "Voltar",
            listenerPositiveButton = {
                onBack()
            }
        )
    }

    private fun onBack() {
        viewModel.processInialized = false
        viewModel.isFromActivity = true
        viewModel.onClearRequest()
        (activity as GuideAuthorizerActivity).goBack()
    }

    private fun verifyButtonEnabled() {
        binding.buttonProcessRequest.isEnabled =
            viewModel.verifyButtonNewRequest()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // O helper não deve manter referência ao Fragment após sua destruição.
//        imagePickerHelper.clear()
    }

    companion object {
        fun newInstance(): ProcessRequestFragment = ProcessRequestFragment()

        const val TAKE_PICTURE = "Tirar Foto"
        const val GALLERY = "Abrir Galeria"
        const val CANCEL = "Cancelar"
        const val BOTTOM_SHEET_TAG = "GUIDE_AUTHORIZER_BOTTOM_SHEET"
    }
}
