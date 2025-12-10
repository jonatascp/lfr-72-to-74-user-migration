# User Migration Tool (Liferay 7.2 → Liferay 7.4)

This project provides a set of scripts to migrate users from a **Liferay
7.2 database** into a **Liferay 7.4 instance**, preserving login
credentials, personal information, and custom fields.

------------------------------------------------------------------------

## 📌 Overview

The migration process is divided into two steps:

1.  **Importing users** (core user data, including hashed passwords)\
2.  **Importing custom fields** (Expando attributes)

Both steps require preparing JSON files that will serve as input for the
Groovy import scripts.

------------------------------------------------------------------------

## 🧩 1. Preparing the `users-array.json` File

Create a file named **`users-array.json`** containing all users
retrieved from the Liferay 7.2 database.

The format must follow the structure below:

``` json
[
    {
        "emailAddress": "user001@liferay.com.br",
        "screenName": "user001",
        "firstName": "User",
        "middleName": "",
        "lastName": "001",
        "jobTitle": "",
        "passwordHash": "{PBKDF2WITHHMACSHA1}AAAAoAAK/IAUiTcCfoGG5r9N34/K4HP3iSn/Xd4sN3aI/ryw",
        "male": true,
        "birthdayYear": 1970,
        "birthdayMonth": 0,
        "birthdayDay": 1
    },
    {
        "emailAddress": "user002@liferay.com.br",
        "screenName": "user002",
        "firstName": "User",
        "middleName": "",
        "lastName": "002",
        "jobTitle": "",
        "passwordHash": "{PBKDF2WITHHMACSHA1}AAAAoAAK/IAUiTcCfoGG5r9N34/K4HP3iSn/Xd4sN3aI/ryw",
        "male": true,
        "birthdayYear": 1970,
        "birthdayMonth": 0,
        "birthdayDay": 1
    }
]
```

------------------------------------------------------------------------

## 🧩 2. Preparing the `custom-fields-array.json` File

Create a file named **`custom-fields-array.json`** containing all
Expando (custom field) values associated with users.

The structure must be:

``` json
[
    {
        "screenName": "user001",
        "emailAddress": "user001@liferay.com.br",
        "fieldName": "cpf",
        "fieldValue": "999.111.222-33"
    },
    {
        "screenName": "user002",
        "emailAddress": "user002@liferay.com.br",
        "fieldName": "additionalEmail",
        "fieldValue": "email adicional"
    }
]
```

------------------------------------------------------------------------

## ▶️ Running the Import Scripts

After preparing both JSON files, run the Groovy scripts inside Liferay's
**Script Console**:

1.  **User import**\
    Script: `create-user-batch.groovy`

2.  **Custom fields import**\
    Script: `add-custom-field-batch.groovy`

Each script processes the JSON arrays in batches, creating users and
populating custom fields accordingly.

------------------------------------------------------------------------

## 📁 Repository Structure

    /
    ├── users-array.json
    ├── custom-fields-array.json
    ├── create-user-batch.groovy
    ├── add-custom-field-batch.groovy
    └── README.md

------------------------------------------------------------------------

## ✔️ Notes

-   Password hashes are preserved exactly as exported from Liferay 7.2.
-   Users will authenticate normally after the migration with their
    existing credentials.
-   Custom fields must be created in advance in Liferay 7.4 before
    running the import script.
-   Ensure the JSON format is strictly followed to avoid script parsing
    errors.
