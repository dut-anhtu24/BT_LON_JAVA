# Huong dan cai dat (Demo)

## 1. Yeu cau moi truong
- Java 11+
- MySQL 8+
- IDE: VS Code/IntelliJ

## 2. Tao database
1. Tao database (vi du): `code_ai_analyzer`.
2. Import schema:
   - File: `bin/data/Script_MySQL.sql`
3. Chinh sua chuoi ket noi trong `resources/application.properties` neu can.

## 3. Cau hinh API key AI
Co the cau hinh bang bien moi truong hoac System Properties:

- Anthropic (Claude)
  - Env: `ANTHROPIC_API_KEY`
  - System property: `codeai.claude.apiKey`
- OpenAI
  - Env: `OPENAI_API_KEY`
  - System property: `codeai.openai.apiKey`
- Gemini
  - Env: `GEMINI_API_KEY`
  - System property: `codeai.gemini.apiKey`
- Groq
  - Env: `GROQ_API_KEY`
  - System property: `codeai.groq.apiKey`

Neu can doi model, co the chon trong man hinh `System Configuration`.

## 4. Chay ung dung
- Chay main class: `ui.viewmodel.MainFrame`.
- Co the test rieng:
  - `ui.viewmodel.UserManagement`
  - `ui.viewmodel.ManualGrade`
  - `ui.viewmodel.Dashboard`

## 5. Luu y demo
- Man hinh `User Management` double-click da dung mock data.
- Nut `Luu & Danh gia` trong `ManualGrade` dang tra ve ket qua mock.
