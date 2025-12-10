import com.liferay.portal.kernel.service.UserLocalServiceUtil
import com.liferay.portal.kernel.service.ServiceContext
import com.liferay.portal.kernel.util.LocaleUtil
import com.liferay.portal.util.PropsUtil

import groovy.json.JsonSlurper

import java.util.Locale

// ======================
// CONFIG DE LOTE
// ======================

// Quantos usuários por execução
int batchSize = 1000

// Qual lote você quer rodar:
// 0 = registros 0..499
// 1 = registros 500..999
// 2 = registros 1000..1499
int batchNumber = 0  // <-- só mudar esse número a cada execução

// ======================
// CARREGAR ARQUIVO JSON
// ======================

try {
    File dataFile = new File("./users-array.json")

    if (!dataFile.exists()) {
        println "Arquivo NÃO encontrado: " + dataFile.getAbsolutePath()
        return
    }

    println "Lendo dados dos usuários de: " + dataFile.getAbsolutePath()

    def json = new JsonSlurper().parse(dataFile)

    if (!(json instanceof List)) {
        println "O conteúdo do arquivo JSON não é uma lista. Verifique o formato."
        return
    }

    List<Map> usersData = (List<Map>) json

    int totalUsers = usersData.size()
    println "Total de usuários no arquivo: ${totalUsers}"

    int fromIndex = batchNumber * batchSize
    if (fromIndex >= totalUsers) {
        println "Batch inicial (${fromIndex}) está fora do range. Nada a processar."
        return
    }

    int toIndex = Math.min(fromIndex + batchSize, totalUsers)

    println "Processando usuários do índice ${fromIndex} até ${toIndex - 1}"

    def batchUsers = usersData.subList(fromIndex, toIndex)

    // ======================
    // FUNÇÃO AUXILIAR
    // ======================

    def createOrUpdateUser = { Map u ->

        Locale locale = LocaleUtil.BRAZIL

        long[] defaultGroupIds = [] as long[]
        long[] defaultRoleIds = [] as long[]
        long[] defaultOrganizationIds = [] as long[]
        long[] defaultUserGroupIds = [] as long[]

        boolean sendEmail = false

        long companyId = 99774110648324L  // mantém o que você já usava

        String emailAddress  = u.emailAddress
        String screenName    = u.screenName
        String firstName     = (u.firstName ?: "") as String
        String middleName    = (u.middleName ?: "") as String
        String lastName      = (u.lastName ?: "") as String
        String jobTitle      = (u.jobTitle ?: "") as String
        String passwordHash  = u.passwordHash
        boolean male         = (u.male != null ? u.male : true)
        int birthdayYear     = (u.birthdayYear ?: 1970) as int
        int birthdayMonth    = (u.birthdayMonth ?: 0) as int
        int birthdayDay      = (u.birthdayDay ?: 1) as int
        int typeUser         = 1 as int

        def existing = UserLocalServiceUtil.fetchUserByEmailAddress(companyId, emailAddress)

        if (existing != null) {
            println "Usuário já existe, atualizando senha (email=${emailAddress}, userId=${existing.userId})"

            if (passwordHash) {
                UserLocalServiceUtil.updatePasswordManually(
                    existing.userId, passwordHash, true, false, new Date()
                )
            }

            return existing
        }

        long creatorUserId = 0L
        boolean autoPassword = true
        String password1 = null
        String password2 = null

        boolean autoScreenName = (screenName == null || screenName.trim().isEmpty())
        if (autoScreenName) {
            screenName = null
        }

        long facebookId = 0L
        String openId = null

        int prefixId = 0
        int suffixId = 0

        boolean defaultUser = false

        ServiceContext serviceContext = new ServiceContext()
        serviceContext.setCompanyId(companyId)

        def user = UserLocalServiceUtil.addUser(
            creatorUserId,
            companyId,
            autoPassword,
            password1,
            password2,
            autoScreenName,
            screenName,
            emailAddress,
            locale,
            firstName,
            middleName,
            lastName,
            prefixId,
            suffixId,
            male,
            birthdayMonth,
            birthdayDay,
            birthdayYear,
            jobTitle,
            typeUser,
            defaultGroupIds,
            defaultOrganizationIds,
            defaultRoleIds,
            defaultUserGroupIds,
            sendEmail,
            serviceContext
        )

        println "Usuário criado: email=${emailAddress}, screenName=${user.screenName}"

        if (passwordHash) {
            UserLocalServiceUtil.updatePasswordManually(
                user.userId, passwordHash, true, false, new Date()
            )
            println "  Senha atualizada com hash legado"
        }

        return user
    }

    // ======================
    // EXECUÇÃO DO LOTE
    // ======================

    batchUsers.eachWithIndex { u, idx ->
        int globalIndex = fromIndex + idx
        try {
            println "Processando índice ${globalIndex} - email=${u.emailAddress}"
            createOrUpdateUser(u)
        } catch (Throwable t) {
            println "Erro ao processar usuário (índice=${globalIndex}, email=${u.emailAddress}): ${t.message}"
            t.printStackTrace()
        }
    }

    println "Processo do lote concluído. Intervalo: ${fromIndex} .. ${toIndex - 1}"

} catch (Throwable e) {
    println "Erro geral no script: ${e.message}"
    e.printStackTrace()
}
