use crate::models::MInventario;
use serde_json::json;

pub struct ServicioAnalisisIA;

impl ServicioAnalisisIA {
    pub fn consultar_ollama(endpoint: &str, modelo: &str, contexto_datos: &str) -> Result<String, String> {
        let client = reqwest::blocking::Client::builder()
            .timeout(std::time::Duration::from_secs(90))
            .build()
            .map_err(|e| e.to_string())?;

        let prompt_sistema = "Eres un analista experto en retail y gestión de inventarios para la tienda 'La Rosita'. \
        Analiza los datos reales proporcionados y responde en español dividiendo tu respuesta exactamente en:\n\n\
        1. ANÁLISIS DE VENTAS:\n\
        2. REABASTECIMIENTO SUGERIDO:";

        let body = json!({
            "model": modelo,
            "stream": false,
            "options": { "temperature": 0.3 },
            "messages": [
                { "role": "system", "content": prompt_sistema },
                { "role": "user", "content": contexto_datos }
            ]
        });

        let res = client.post(endpoint)
            .json(&body)
            .send()
            .map_err(|e| format!("Error al conectar con Ollama en {}: {}", endpoint, e))?;

        let json_resp: serde_json::Value = res.json().map_err(|e| e.to_string())?;
        
        json_resp["message"]["content"]
            .as_str()
            .map(|s| s.to_string())
            .ok_or_else(|| "No se recibió respuesta válida de Ollama.".to_string())
    }
}
