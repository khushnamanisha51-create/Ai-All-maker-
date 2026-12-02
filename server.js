import express from 'express';
import cors from 'cors';
import { GoogleGenAI } from '@google/genai';

const app = express();
const PORT = process.env.PORT || 10000;

app.use(cors());
app.use(express.json({ limit: '2mb' }));

const apiKey = process.env.GEMINI_API_KEY;
const ai = new GoogleGenAI({ apiKey });

// Primary model from env or default, plus fallback models
const PRIMARY_MODEL = process.env.GEMINI_MODEL || 'gemini-2.5-flash';
const FALLBACK_MODELS = [
  PRIMARY_MODEL,
  'gemini-2.5-flash',
  'gemini-2.0-flash'
].filter((v, i, arr) => arr.indexOf(v) === i);

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

function isRetryableError(err) {
  const msg = String(err?.message || err || '').toLowerCase();
  return (
    msg.includes('high demand') ||
    msg.includes('overloaded') ||
    msg.includes('unavailable') ||
    msg.includes('429') ||
    msg.includes('503') ||
    msg.includes('500') ||
    msg.includes('resource_exhausted') ||
    msg.includes('deadline') ||
    msg.includes('timeout')
  );
}

function cleanHtmlOutput(rawText = '') {
  let cleaned = rawText.trim();
  cleaned = cleaned.replace(/^```html\s*/i, '').replace(/^```\s*/i, '').replace(/```$/i, '').trim();
  return cleaned;
}

async function generateWithRetry(prompt, systemInstruction) {
  let lastError = null;

  for (const model of FALLBACK_MODELS) {
    const maxAttempts = 3;

    for (let attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        const response = await ai.models.generateContent({
          model,
          contents: prompt,
          config: {
            systemInstruction,
            temperature: 0.7
          }
        });

        const text = cleanHtmlOutput(response?.text || '');
        if (!text) {
          throw new Error('Empty response received from model.');
        }
        return { html: text, modelUsed: model };
      } catch (err) {
        lastError = err;
        console.warn(`[Model: ${model} | Attempt: ${attempt}/${maxAttempts}] Error:`, err?.message || err);

        if (!isRetryableError(err) || attempt === maxAttempts) {
          break;
        }

        // Wait a bit longer with each retry (2s, 4s)
        await sleep(attempt * 2000);
      }
    }
  }

  throw lastError || new Error('Unable to generate response right now.');
}

app.get('/', (req, res) => {
  res.json({ status: 'ok', service: 'ai-all-maker-api' });
});

app.post('/api/generate', async (req, res) => {
  try {
    if (!apiKey) {
      return res.status(500).json({ error: 'GEMINI_API_KEY is missing on server.' });
    }

    const { mode = 'generate', projectType = 'website', projectName = 'Project', prompt = '', currentHtml = '', editPrompt = '' } = req.body || {};

    const systemInstruction = `
You are an expert web, mobile UI, and HTML5 game builder.
Return ONLY a complete, self-contained single-file HTML document (including inline <style> and <script>).
Do NOT wrap the output in markdown code fences like \`\`\`html.
Make sure the UI is responsive, clean, working, and mobile-friendly.
`;

    let finalPrompt = '';

    if (mode === 'edit') {
      if (!editPrompt.trim()) {
        return res.status(400).json({ error: 'Edit instructions are required.' });
      }
      finalPrompt = `
Project Type: ${projectType}
Project Name: ${projectName}
Requested Changes: ${editPrompt}

Update the existing HTML code below according to the requested changes and return the complete updated HTML:
${currentHtml}
`;
    } else {
      if (!prompt.trim()) {
        return res.status(400).json({ error: 'Prompt is required.' });
      }
      finalPrompt = `
Build a ${projectType} named "${projectName}".
Requirements: ${prompt}
`;
    }

    const result = await generateWithRetry(finalPrompt, systemInstruction);
    return res.json({ html: result.html, modelUsed: result.modelUsed });
  } catch (err) {
    console.error('Generation failed:', err);
    const friendlyMsg = isRetryableError(err)
      ? 'AI service is busy right now after multiple retries. Please try again in a few moments.'
      : (err?.message || 'Failed to generate project.');

    return res.status(503).json({ error: friendlyMsg });
  }
});

app.listen(PORT, () => {
  console.log(`AI All Maker API server running on port ${PORT}`);
});
  
