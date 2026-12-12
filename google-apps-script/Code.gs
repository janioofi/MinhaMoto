    function doPost(event) {
      try {
        const request = JSON.parse(event.postData.contents);
        const properties = PropertiesService.getScriptProperties();
        const expectedToken = properties.getProperty("MINHA_MOTO_TOKEN");
        const spreadsheetId = properties.getProperty("MINHA_MOTO_SPREADSHEET_ID");

        if (!expectedToken || request.token !== expectedToken) {
          return jsonResponse({ ok: false, error: "Chave de acesso inválida." });
        }
        if (!spreadsheetId || request.spreadsheetId !== spreadsheetId) {
          return jsonResponse({ ok: false, error: "ID da planilha não corresponde à configuração do script." });
        }
        if (!request.sheets || typeof request.sheets !== "object") {
          return jsonResponse({ ok: false, error: "Dados de planilha ausentes ou inválidos." });
        }

        const spreadsheet = SpreadsheetApp.openById(spreadsheetId);
        Object.keys(request.sheets).forEach(function (name) {
          const tab = request.sheets[name];
          if (!["Veiculos", "Lancamentos", "Abastecimentos", "Manutencoes", "ItensManutencao",
                "Despesas", "Lembretes", "Anexos", "Resumo"].includes(name) ||
              !tab || !Array.isArray(tab.headers) || !Array.isArray(tab.rows)) {
            throw new Error("Estrutura inválida para a aba " + name + ".");
          }
          upsertRows(spreadsheet, name, tab.headers, tab.rows);
        });

        return jsonResponse({ ok: true, spreadsheetId: spreadsheetId });
      } catch (error) {
        return jsonResponse({ ok: false, error: String(error.message || error) });
      }
    }

    function authorizeSpreadsheetAccess() {
      const spreadsheetId = PropertiesService.getScriptProperties()
        .getProperty("MINHA_MOTO_SPREADSHEET_ID");
      if (!spreadsheetId) throw new Error("Configure MINHA_MOTO_SPREADSHEET_ID nas propriedades do script.");
      return SpreadsheetApp.openById(spreadsheetId).getName();
    }

    function upsertRows(spreadsheet, name, headers, rows) {
      const sheet = spreadsheet.getSheetByName(name) || spreadsheet.insertSheet(name);
      const width = headers.length;
      if (width === 0) throw new Error("A aba " + name + " não tem colunas.");

      let current = sheet.getLastRow() > 0
        ? sheet.getRange(1, 1, sheet.getLastRow(), width).getValues()
        : [];
      const header = headers.map(String);
      if (current.length === 0) {
        current.push(header);
      } else {
        current[0] = header;
      }

      if (name === "Resumo") {
        const values = [header].concat(rows.map(function (row) {
          return normalizeRow(row, width);
        }));
        sheet.clearContents();
        sheet.getRange(1, 1, values.length, width).setValues(values);
        return;
      }

      const uniqueRows = [header];
      const rowById = new Map();
      for (let index = 1; index < current.length; index++) {
        const id = String(current[index][0] || "");
        if (!id) continue;
        const existingIndex = rowById.get(id);
        if (existingIndex === undefined) {
          rowById.set(id, uniqueRows.length);
          uniqueRows.push(current[index]);
        } else {
          uniqueRows[existingIndex] = current[index];
        }
      }
      current = uniqueRows;
      rows.forEach(function (row) {
        const values = normalizeRow(row, width);
        const id = String(values[0] || "");
        if (!id) throw new Error("Registro sem identificador na aba " + name + ".");
        const existingIndex = rowById.get(id);
        if (existingIndex === undefined) {
          rowById.set(id, current.length);
          current.push(values);
        } else {
          current[existingIndex] = values;
        }
      });

      sheet.getRange(1, 1, current.length, width).setValues(current);
    }

    function normalizeRow(row, width) {
      if (!Array.isArray(row)) throw new Error("Linha de dados inválida.");
      return Array.from({ length: width }, function (_, index) {
        const value = row[index];
        return value === null || value === undefined ? "" : value;
      });
    }

    function jsonResponse(value) {
      return ContentService.createTextOutput(JSON.stringify(value))
        .setMimeType(ContentService.MimeType.JSON);
    }
