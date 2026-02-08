# Persist to current user environment variables (effective after reopening terminal)

# 1) Fill in your own secrets first
setx R2_ACCESS_KEY "YOUR_R2_ACCESS_KEY"
setx R2_SECRET_KEY "YOUR_R2_SECRET_KEY"
setx SILICONFLOW_API_KEY "YOUR_SILICONFLOW_API_KEY"
setx OPENAI_API_KEY "YOUR_OPENAI_API_KEY"

# 2) Project fixed parameters
setx R2_ENDPOINT "https://1d030f9b4ce6ee617313bc33f2f233da.r2.cloudflarestorage.com"
setx R2_BUCKET_NAME "video"

setx SILICONFLOW_API_URL "https://api.siliconflow.cn/v1/audio/transcriptions"
setx SILICONFLOW_MODEL "FunAudioLLM/SenseVoiceSmall"

setx OPENAI_API_URL "https://api-inference.modelscope.cn/v1/chat/completions"
setx OPENAI_MODEL "ZhipuAI/GLM-4.7"
setx OPENAI_MAX_TOKENS "16384"
setx OPENAI_TEMPERATURE "0.7"

