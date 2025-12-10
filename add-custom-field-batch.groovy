import com.liferay.portal.kernel.service.UserLocalServiceUtil
import com.liferay.portal.kernel.util.PortalUtil

import com.liferay.expando.kernel.service.ExpandoTableLocalServiceUtil
import com.liferay.expando.kernel.service.ExpandoColumnLocalServiceUtil
import com.liferay.expando.kernel.service.ExpandoValueLocalServiceUtil
import com.liferay.expando.kernel.model.ExpandoColumnConstants

import com.liferay.portal.util.PropsUtil
import groovy.json.JsonSlurper

// ======================================================
// 0) CONFIGURAÇÃO DE BATCH
// ======================================================

// Quantos registros por execução
int batchSize = 16000

// Qual lote rodar:
// 0 = índices 0..499
// 1 = 500..999
// 2 = 1000..1499
int batchNumber = 5  // <-- só alterar esse número a cada execução

// ======================================================
// 1) CARREGAR ARQUIVO JSON GERADO ANTERIORMENTE
//    (custom-fields-array.json)
// ======================================================

File dataFile = new File("./custom-fields-array.json")

if (!dataFile.exists()) {
    println "Arquivo de dados NÃO encontrado: ${dataFile.getAbsolutePath()}"
    return
}

println "Lendo dados de custom fields de: ${dataFile.getAbsolutePath()}"

def json = new JsonSlurper().parse(dataFile)

if (!(json instanceof List)) {
    println "O conteúdo do JSON não é uma lista. Verifique o formato do arquivo."
    return
}

List<Map> rows = (List<Map>) json

int totalRows = rows.size()
println "Total de linhas de custom fields no arquivo: ${totalRows}"

// Cálculo do range do batch
int fromIndex = batchNumber * batchSize
if (fromIndex >= totalRows) {
    println "Batch inicial (${fromIndex}) está fora do range. Nada a processar."
    return
}

int toIndex = Math.min(fromIndex + batchSize, totalRows)
println "Processando linhas de índice ${fromIndex} até ${toIndex - 1}"

List<Map> batchRows = rows.subList(fromIndex, toIndex)

// ======================================================
// 2) CONFIGURAÇÃO GERAL DO EXPANDO
// ======================================================

long companyId = 99774110648324L

String className = com.liferay.portal.kernel.model.User.class.name
long classNameId = PortalUtil.getClassNameId(className)

// Nome da tabela de custom fields (padrão do Control Panel)
String tableName = "CUSTOM_FIELDS"

// Garante que a tabela de custom fields exista
def expandoTable = ExpandoTableLocalServiceUtil.fetchTable(companyId, classNameId, tableName)
if (expandoTable == null) {
    expandoTable = ExpandoTableLocalServiceUtil.addTable(companyId, classNameId, tableName)
    println "Tabela de custom fields criada: ${tableName}"
}

// Cache simples pra evitar recriar colunas
def columnCache = [:]  // fieldName -> true

// ======================================================
// 3) PROCESSAMENTO DAS LINHAS DO LOTE
// ======================================================

batchRows.eachWithIndex { row, idxInBatch ->
    int globalIndex = fromIndex + idxInBatch

    String screenName   = (row.screenName ?: "").trim()
    String emailAddress = (row.emailAddress ?: "").trim()
    String fieldName    = (row.fieldName ?: "").trim()
    String fieldValue   = row.fieldValue?.toString() ?: ""

    if (!fieldName) {
        println ">> [idx=${globalIndex}] Ignorando linha sem fieldName: ${row}"
        return
    }

    // 3.1 – Localiza usuário no 7.4
    def user = null

    if (emailAddress) {
        user = UserLocalServiceUtil.fetchUserByEmailAddress(companyId, emailAddress)
    }

    if (user == null && screenName) {
        user = UserLocalServiceUtil.fetchUserByScreenName(companyId, screenName)
    }

    if (user == null) {
        println "!! [idx=${globalIndex}] Usuário NÃO encontrado para email='${emailAddress}' / screenName='${screenName}' – campo '${fieldName}' NÃO aplicado."
        return
    }

    // 3.2 – Garante que a coluna do custom field exista
    if (!columnCache.containsKey(fieldName)) {
        def column = ExpandoColumnLocalServiceUtil.fetchColumn(expandoTable.tableId, fieldName)
        if (column == null) {
            int columnType

            // ComboBox = array de string
            if (fieldName == "userType") {
                columnType = ExpandoColumnConstants.STRING_ARRAY
            } else {
                columnType = ExpandoColumnConstants.STRING
            }

            column = ExpandoColumnLocalServiceUtil.addColumn(
                expandoTable.tableId,
                fieldName,
                columnType
            )
            println ">> Coluna de custom field criada: ${fieldName}"
        }
        columnCache[fieldName] = true
    }

    def valueToPersist

    if (fieldName == "userType") {
        // campo combo → array de string
        valueToPersist = fieldValue ? ([fieldValue] as String[]) : null
    } else {
        valueToPersist = fieldValue
    }

    // 3.3 – Grava o valor do custom field para o usuário
    ExpandoValueLocalServiceUtil.addValue(
        companyId,
        className,
        tableName,
        fieldName,
        user.userId,
        valueToPersist
    )

    println "OK [idx=${globalIndex}]: userId=${user.userId}, email='${user.emailAddress}', field='${fieldName}', value='${fieldValue}'"
}

println "Processo de custom fields concluído para o lote ${batchNumber} (índices ${fromIndex}..${toIndex - 1})."
