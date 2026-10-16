package br.com.policlinsaude.ui.activities.guidAuthorizer

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Base64
import android.util.Base64OutputStream
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.policlinsaude.data.local.SessionManager
import br.com.policlinsaude.data.models.BeneficiarioModel
import br.com.policlinsaude.data.models.BeneficiariosRequestModel
import br.com.policlinsaude.data.models.BeneficiariosResponseModel
import br.com.policlinsaude.data.models.CitiesResponseModel
import br.com.policlinsaude.data.models.CityRequestModel
import br.com.policlinsaude.data.models.ComumModel
import br.com.policlinsaude.data.models.GuideAuthorizerItemsModel
import br.com.policlinsaude.data.models.GuideAuthorizerQuestionsItemsModel
import br.com.policlinsaude.data.models.GuideAuthorizerQuestionsModel
import br.com.policlinsaude.data.models.GuideAuthorizerRequestCancelModel
import br.com.policlinsaude.data.models.GuideAuthorizerRequestModel
import br.com.policlinsaude.data.models.GuideAuthorizerRequestResponseModel
import br.com.policlinsaude.data.models.GuideAuthorizerResponseCancelModel
import br.com.policlinsaude.data.models.GuideAuthorizerResponseModel
import br.com.policlinsaude.data.models.GuideAuthorizerResponsePicturesDetailsModel
import br.com.policlinsaude.data.models.GuideModel
import br.com.policlinsaude.data.models.PictureSave
import br.com.policlinsaude.data.models.ProcessRequestModel
import br.com.policlinsaude.data.models.ProcessRequestPhotosModel
import br.com.policlinsaude.data.models.ProcessRequestSendAnswerAttachmentModel
import br.com.policlinsaude.data.models.ProcessRequestSendAnswerModel
import br.com.policlinsaude.data.models.ProcessResponsePhotosModel
import br.com.policlinsaude.data.models.ResponseDeadlineModel
import br.com.policlinsaude.data.models.UserModel
import br.com.policlinsaude.data.repositories.AppRepository
import br.com.policlinsaude.data.services.ServerErrorResponse
import br.com.policlinsaude.util.helpers.UiState
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File

class GuideAuthorizerViewModel(
    private val appRepository: AppRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    var isFromActivity: Boolean = false
    var processInialized: Boolean = false

    private var token: String = sessionManager.getToken()

    private val _responseGuideAuthorizer: MutableLiveData<UiState<GuideAuthorizerResponseModel>> = MutableLiveData()
    val guideAuthorizer: LiveData<UiState<GuideAuthorizerResponseModel>> get() = _responseGuideAuthorizer

    private val _responseUser: MutableLiveData<UiState<UserModel>> = MutableLiveData()
    val user: LiveData<UiState<UserModel>> get() = _responseUser

    private val _responseCities: MutableLiveData<UiState<CitiesResponseModel>> = MutableLiveData()
    val cities: LiveData<UiState<CitiesResponseModel>> get() = _responseCities

    private val _responseGuideAuthorizerRequest: MutableLiveData<UiState<GuideAuthorizerRequestResponseModel>> = MutableLiveData()
    val authorizer: LiveData<UiState<GuideAuthorizerRequestResponseModel>> get() = _responseGuideAuthorizerRequest

    private val _responseGuideAuthorizerCancel: MutableLiveData<UiState<GuideAuthorizerResponseCancelModel>> = MutableLiveData()
    val guideAuthorizerCancel: LiveData<UiState<GuideAuthorizerResponseCancelModel>> get() = _responseGuideAuthorizerCancel

    private val _responsePhotos: MutableLiveData<UiState<ProcessResponsePhotosModel>> = MutableLiveData()
    val photosResponse: LiveData<UiState<ProcessResponsePhotosModel>> get() = _responsePhotos

    private val _responseDeadlines: MutableLiveData<UiState<ResponseDeadlineModel>> = MutableLiveData()
    val deadlines: LiveData<UiState<ResponseDeadlineModel>> get() = _responseDeadlines

    private val _responseGuideDetail: MutableLiveData<UiState<GuideAuthorizerRequestResponseModel>> = MutableLiveData()
    val details: LiveData<UiState<GuideAuthorizerRequestResponseModel>> get() = _responseGuideDetail

    private val _responsePicturesDetail: MutableLiveData<UiState<GuideAuthorizerResponsePicturesDetailsModel>> = MutableLiveData()
    val picturesDetails: LiveData<UiState<GuideAuthorizerResponsePicturesDetailsModel>> get() = _responsePicturesDetail

    private val _responseQuestions: MutableLiveData<UiState<GuideAuthorizerQuestionsModel>> = MutableLiveData()
    val questions: LiveData<UiState<GuideAuthorizerQuestionsModel>> get() = _responseQuestions

    private val _responseGuide: MutableLiveData<UiState<GuideModel>> = MutableLiveData()
    val guide: LiveData<UiState<GuideModel>> get() = _responseGuide

    private val _responseSendAnswer: MutableLiveData<UiState<ComumModel>> = MutableLiveData()
    val sendAnswer: LiveData<UiState<ComumModel>> get() = _responseSendAnswer

    private val _responseSendAnswerAttachment: MutableLiveData<UiState<ComumModel>> = MutableLiveData()
    val sendAnswerAttachment: LiveData<UiState<ComumModel>> get() = _responseSendAnswerAttachment

    private val _dependets: MutableLiveData<UiState<BeneficiariosResponseModel>> = MutableLiveData()
    val dependets: LiveData<UiState<BeneficiariosResponseModel>> get() = _dependets

    var guideAuthorizerSelected: MutableLiveData<MutableList<GuideAuthorizerItemsModel>> = MutableLiveData(arrayListOf())

    var processRequestModel: ProcessRequestModel = ProcessRequestModel()

    var fotos: MutableList<Bitmap?> = mutableListOf()

    var attachmentResponse: MutableList<PictureSave> = mutableListOf()
    var attachmentQuestion: MutableList<PictureSave> = mutableListOf()

    var questionsAndAnswers: GuideAuthorizerQuestionsItemsModel = GuideAuthorizerQuestionsItemsModel()
    var beneficiario: BeneficiarioModel? = null

    // =====================================================================
    // FOTOS / ANEXOS
    // =====================================================================
    fun attachmentResponseJPG(bitmap: Bitmap?, format: String, file: File?): PictureSave {

        val bos = ByteArrayOutputStream()
        val b64 = if (format == ".jpeg") {

            val bitmap2 = if (bitmap?.height!! > 1920 && bitmap.width > 1080) {
                Bitmap.createScaledBitmap(bitmap, 1920, 1080, false)
            } else {
                bitmap
            }
            bitmap2.compress(Bitmap.CompressFormat.JPEG, 95, bos)
            Base64.encodeToString(bos.toByteArray(), Base64.DEFAULT)
        } else {
            file?.let { convertImageFileToBase64(it) }
        }

        return PictureSave(
            base64 = b64,
            bitmap = bitmap,
            format = format,
            file = file
        )
    }

    fun convertImageFileToBase64(imageFile: File?): String {
        return ByteArrayOutputStream().use { outputStream ->
            Base64OutputStream(outputStream, Base64.NO_WRAP).use { base64FilterStream ->
                imageFile?.inputStream().use { inputStream ->
                    inputStream?.copyTo(base64FilterStream)
                }
            }
            return@use outputStream.toString()
        }
    }

    // =====================================================================
    // SELEÇÃO DE GUIAS
    // =====================================================================
    fun guidAuthorizerSelectedClean() {
        guideAuthorizerSelected = MutableLiveData(arrayListOf())
    }

    fun addSelectedGuideAuthorizer(item: GuideAuthorizerItemsModel) {
        guideAuthorizerSelected.value?.add(item)
    }

    fun removeSelectedGuideAuthorizer(item: GuideAuthorizerItemsModel) {
        guideAuthorizerSelected.value?.remove(item)
    }

    // =====================================================================
    // SOLICITAÇÃO (PROCESS REQUEST)
    // =====================================================================
    fun setUserProcessRequest(name: String?, phone: String?, emailuser: String?, semGes: Int, pOrdem: Int) {
        processRequestModel.apply {
            sdtAutCabecalho.apply {
                interlocutor = name.orEmpty()
                telefone = phone.orEmpty()
                email = emailuser.orEmpty()
                semanaGestacional = semGes
                ordem = pOrdem
            }
        }
    }

    fun setRequestData(covid: String) {
        processRequestModel.sdtAutCabecalho.referenteCOVID = covid
    }

    fun setSchedule(schedule: String) {
        processRequestModel.sdtAutCabecalho.agendado = schedule
    }

    fun setDataService(dataService: String) {
        processRequestModel.sdtAutCabecalho.dataAtendimento = dataService
    }

    fun setCity(city: String) {
        val filter = cities.value?.let { state ->
            (state as? UiState.Success)?.data?.sdtAutCidades?.firstOrNull { it.descricao == city }
        }
        processRequestModel.sdtAutCabecalho.apply {
            cidadeDes = filter?.descricao.orEmpty()
            cidadeCod = filter?.codigo ?: 0
        }
    }

    fun setCityDesc(city: String) {
        processRequestModel.sdtAutCabecalho.cidadeAtendimento = city
    }

    fun setLocationService(location: String) {
        processRequestModel.sdtAutCabecalho.prestador = location
    }

    fun clearUserAll() {
        _responseUser.value = UiState.Success(UserModel())
        processRequestModel = ProcessRequestModel()
    }

    fun clearAnswer() {
        _responseSendAnswer.value = UiState.Empty
        attachmentQuestion = mutableListOf()
        _responseSendAnswerAttachment.value = UiState.Empty
    }

    fun isListBeneficiaryEnable(): Boolean {
        return sessionManager.getSelecaoBeneficiarioAtiva()
    }

    fun setUser(nome: String, matricula: String, ordem: String) {
        this.beneficiario = BeneficiarioModel(matricula, ordem, nome)
    }


    // =====================================================================
    // ENDPOINTS (AppRepository / AppService)
    // =====================================================================
    fun onGetListGuideAuthorizer() {
        viewModelScope.launch {
            try {
                _responseGuideAuthorizer.postValue(UiState.Loading)
                _responseGuideAuthorizer.postValue(
                    UiState.Success(
                        appRepository.onGetGuideAuthorizer(GuideAuthorizerRequestModel(token = token))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseGuideAuthorizer.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onGetDependents() {
        viewModelScope.launch {
            try {
                _dependets.postValue(UiState.Loading)
                _dependets.postValue(
                    UiState.Success(
                        appRepository.onGetDependents(BeneficiariosRequestModel(token = token))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _dependets.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onGetUser() {
        viewModelScope.launch {
            try {
                _responseUser.postValue(UiState.Loading)
                _responseUser.postValue(
                    UiState.Success(
                        appRepository.onGetProfile(token = token, verify = 1)
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseUser.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onGetCities() {
        viewModelScope.launch {
            try {
                _responseCities.postValue(UiState.Loading)
                _responseCities.postValue(
                    UiState.Success(
                        appRepository.onGetCities(CityRequestModel(token))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseCities.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostRequestGuideAuthorizer() {
        viewModelScope.launch {
            try {
                processRequestModel.token = token
                _responseGuideAuthorizerRequest.postValue(UiState.Loading)
                _responseGuideAuthorizerRequest.postValue(
                    UiState.Success(
                        appRepository.onPostGuideAuthorizer(processRequestModel)
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseGuideAuthorizerRequest.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostRequestDeadlines() {
        viewModelScope.launch {
            try {
                _responseDeadlines.postValue(UiState.Loading)
                _responseDeadlines.postValue(
                    UiState.Success(
                        appRepository.onPostRequestDeadlines(CityRequestModel(token))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseDeadlines.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostRequestGuideAuthorizerCancel() {
        viewModelScope.launch {
            val body = GuideAuthorizerRequestCancelModel()
            guideAuthorizerSelected.value?.forEachIndexed { index, item ->
                body.token = token
                body.numeroWEB = item.numeroWEB.orEmpty()
                if (index == guideAuthorizerSelected.value!!.lastIndex) {
                    try {
                        _responseGuideAuthorizerCancel.postValue(UiState.Loading)
                        _responseGuideAuthorizerCancel.postValue(
                            UiState.Success(
                                appRepository.onPostGuideAuthorizerCancel(body)
                            )
                        )
                    } catch (e: ServerErrorResponse) {
                        _responseGuideAuthorizerCancel.postValue(UiState.Error(e.message ?: "", e))
                    }
                } else {
                    appRepository.onPostGuideAuthorizerCancel(body)
                }
            }
        }
    }


    fun onPostRequestGuideAuthorizerPhotos(number: String) {
        viewModelScope.launch {
            val pictures = attachmentResponse.map {
                ProcessRequestPhotosModel(
                    token = token,
                    numeroWEB = number,
                    arquivo = it.base64,
                    extensao = it.format
                )
            }

            pictures.forEachIndexed { index, processRequestPhotosModel ->
                if (index == pictures.lastIndex) {
                    try {
                        _responsePhotos.postValue(UiState.Loading)
                        _responsePhotos.postValue(
                            UiState.Success(
                                appRepository.onPostGuideAuthorizerPhotos(processRequestPhotosModel)
                            )
                        )
                    } catch (e: ServerErrorResponse) {
                        _responsePhotos.postValue(UiState.Error(e.message ?: "", e))
                    }
                } else {
                    appRepository.onPostGuideAuthorizerPhotos(processRequestPhotosModel)
                }
            }
        }
    }

    fun onPostAnswer(number: String, id: String, answer: String) {
        viewModelScope.launch {
            try {
                _responseSendAnswer.postValue(UiState.Loading)
                _responseSendAnswer.postValue(
                    UiState.Success(
                        appRepository.onPostGuideAnswer(
                            ProcessRequestSendAnswerModel(token, number.toInt(), id.toInt(), answer)
                        )
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseSendAnswer.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostAnswerAttachment(number: String, answerID: Int?) {
        viewModelScope.launch {
            val pictures = attachmentQuestion.map {
                ProcessRequestSendAnswerAttachmentModel(
                    token = token,
                    numeroWEB = number,
                    arquivo = it.base64,
                    perguntaID = answerID,
                    extensao = it.format
                )
            }

            pictures.forEachIndexed { index, processRequestPhotosModel ->
                if (index == pictures.lastIndex) {
                    try {
                        _responseSendAnswerAttachment.postValue(UiState.Loading)
                        _responseSendAnswerAttachment.postValue(
                            UiState.Success(
                                appRepository.onPostGuideAnswerAttachment(processRequestPhotosModel)
                            )
                        )
                    } catch (e: ServerErrorResponse) {
                        _responseSendAnswerAttachment.postValue(UiState.Error(e.message ?: "", e))
                    }
                } else {
                    appRepository.onPostGuideAnswerAttachment(processRequestPhotosModel)
                }
            }
        }
    }


    fun onPostGuideAuthorizerDetails(number: String) {
        viewModelScope.launch {
            try {
                _responseGuideDetail.postValue(UiState.Loading)
                _responseGuideDetail.postValue(
                    UiState.Success(
                        appRepository.onPostGuideDetails(GuideAuthorizerRequestCancelModel(token, number))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseGuideDetail.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostGuide(number: String) {
        viewModelScope.launch {
            try {
                _responseGuide.postValue(UiState.Loading)
                _responseGuide.postValue(
                    UiState.Success(
                        appRepository.onPostGuide(GuideAuthorizerRequestCancelModel(token, number))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseGuide.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostGuideQuestions(number: String) {
        viewModelScope.launch {
            try {
                _responseQuestions.postValue(UiState.Loading)
                _responseQuestions.postValue(
                    UiState.Success(
                        appRepository.onPostGuideQuestions(GuideAuthorizerRequestCancelModel(token, number))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responseQuestions.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun onPostGuideAuthorizerPicturesDetails(number: String) {
        viewModelScope.launch {
            try {
                _responsePicturesDetail.postValue(UiState.Loading)
                _responsePicturesDetail.postValue(
                    UiState.Success(
                        appRepository.onPostGuidePictures(GuideAuthorizerRequestCancelModel(token, number))
                    )
                )
            } catch (e: ServerErrorResponse) {
                _responsePicturesDetail.postValue(UiState.Error(e.message ?: "", e))
            }
        }
    }

    fun verifyButtonNewRequest(): Boolean {
        if (processRequestModel.sdtAutCabecalho.interlocutor.isNotEmpty()
            && processRequestModel.sdtAutCabecalho.telefone.isNotEmpty()
            && processRequestModel.sdtAutCabecalho.email.isNotEmpty()
            && processRequestModel.sdtAutCabecalho.referenteCOVID.isNotEmpty()
            && processRequestModel.sdtAutCabecalho.agendado.isNotEmpty()
            && processRequestModel.sdtAutCabecalho.cidadeCod > 0
            && attachmentResponse.size > 0
        ) {
            if (processRequestModel.sdtAutCabecalho.agendado.lowercase() == "sim")
                return !processRequestModel.sdtAutCabecalho.dataAtendimento.isNullOrEmpty()
            if (processRequestModel.sdtAutCabecalho.cidadeDes.lowercase().contains("outra"))
                return !processRequestModel.sdtAutCabecalho.cidadeAtendimento.isNullOrEmpty()
            return true
        }
        return false
    }

    fun onClearRequest() {
        fotos = mutableListOf()
        processRequestModel = ProcessRequestModel()
    }
}

