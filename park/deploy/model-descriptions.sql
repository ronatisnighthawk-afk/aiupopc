-- 模型广场简介（园区版、校园版门户和 AI 平台共用的 portal_model 表）。
-- 只填空着的简介：运营后台「模型广场」里改过的不会被覆盖；可重复执行。
-- 用法：docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 ry-vue' < model-descriptions.sql
SET NAMES utf8mb4;

update portal_model set description = case model_name
  when 'qwen3.8-flash' then '通义千问 3.8 Flash：速度快、成本低的通用模型，适合日常问答、写作和高频调用，支持超长上下文。'
  when 'qwen3.8-max' then '通义千问 3.8 旗舰模型：复杂推理、长文写作和专业任务表现更强，支持思考模式。'
  when 'qwen3.8-max-0902' then '通义千问 3.8 旗舰模型的固定版本（0902），输出更稳定，适合需要固定效果的业务。'
  when 'qwen3-coder-flash' then '通义千问编程模型（快速版）：代码生成、补全、改错与解释，按单次输入长度分档计价。'
  when 'kimi-k2.7-code' then 'Kimi 编程模型（仅思考模式）：擅长代码理解与生成、复杂工程任务和智能体编程。'
  when 'qwen3-vl-plus' then '通义千问视觉理解模型：看懂图片和视频，适合图文问答、素材识别与内容审核，按输入长度分档计价。'
  when 'qwen3.5-ocr' then '文字识别模型：从票据、证件、表格和文档图片中提取文字，适合资料整理。'
  when 'qwen3.8-omni-flash' then '全模态模型：可输入文本、图片、音频和视频，一个模型处理多种素材的理解任务。'
  when 'qwen3.7-text-embedding' then '文本向量模型：把文本转成向量，用于知识库检索、语义搜索和相似度计算。'
  when 'qwen3.7-text-rerank' then '重排序模型：对检索结果按相关度重新排序，配合向量检索提升知识库问答的准确度。'
  when 'qwen-image-3.0' then '千问图像生成模型：文生图与图片编辑，适合电商图、海报和封面，按张计费。'
  when 'qwen-image-3.0-pro' then '千问图像生成专业版：画质与细节更高，支持更高分辨率输出，按张计费。'
  when 'wan2.7-image' then '万相 2.7 图像生成模型：适合电商主图、营销海报和插画，按张计费。'
  when 'deepseek-flash' then 'DeepSeek V4.1 Flash：通用对话与推理，速度快、价格低；按官方规则工作日高峰时段价格更高。'
  when 'deepseek-v4-pro' then 'DeepSeek V4 Pro：深度推理与复杂任务，支持思考模式；按官方规则工作日高峰时段价格更高。'
  when 'doubao-seedance-2-5-260628' then '豆包 Seedance 2.5 视频生成：文生视频、图生视频，画面质量与动作表现更好。'
  when 'doubao-seedance-2-0-260128' then '豆包 Seedance 2.0 视频生成：文生视频、图生视频，适合短视频与商品展示。'
  when 'doubao-seedance-2-0-fast-260128' then '豆包 Seedance 2.0 Fast：生成速度更快的视频模型，适合快速出片与批量预览。'
  when 'doubao-seedance-2-0-mini-260615' then '豆包 Seedance 2.0 Mini：成本更低的视频生成模型，适合草稿与大批量生成。'
  else description end
where (description is null or description = '')
  and model_name in ('qwen3.8-flash', 'qwen3.8-max', 'qwen3.8-max-0902', 'qwen3-coder-flash', 'kimi-k2.7-code', 'qwen3-vl-plus',
                     'qwen3.5-ocr', 'qwen3.8-omni-flash', 'qwen3.7-text-embedding', 'qwen3.7-text-rerank', 'qwen-image-3.0',
                     'qwen-image-3.0-pro', 'wan2.7-image', 'deepseek-flash', 'deepseek-v4-pro', 'doubao-seedance-2-5-260628',
                     'doubao-seedance-2-0-260128', 'doubao-seedance-2-0-fast-260128', 'doubao-seedance-2-0-mini-260615');

-- Token 超市里没标厂商的模型
update portal_model set vendor = '阿里巴巴' where model_name in ('wan2.7-image') and (vendor is null or vendor = '');

-- 显示名称：同步进来时等于模型标识，换成好读的名字（只改还没被改过的）
update portal_model set display_name = case model_name
  when 'qwen3.8-flash' then '通义千问 3.8 Flash'
  when 'qwen3.8-max' then '通义千问 3.8 Max'
  when 'qwen3.8-max-0902' then '通义千问 3.8 Max（0902）'
  when 'qwen3-coder-flash' then '通义千问 Coder Flash'
  when 'kimi-k2.7-code' then 'Kimi K2.7 Code'
  when 'qwen3-vl-plus' then '通义千问 VL Plus'
  when 'qwen3.5-ocr' then '通义千问 OCR'
  when 'qwen3.8-omni-flash' then '通义千问 Omni Flash'
  when 'qwen3.7-text-embedding' then '通义文本向量 3.7'
  when 'qwen3.7-text-rerank' then '通义文本重排序 3.7'
  when 'qwen-image-3.0' then '千问图像 3.0'
  when 'qwen-image-3.0-pro' then '千问图像 3.0 Pro'
  when 'wan2.7-image' then '万相 2.7 图像'
  when 'deepseek-flash' then 'DeepSeek V4.1 Flash'
  when 'deepseek-v4-pro' then 'DeepSeek V4 Pro'
  when 'doubao-seedance-2-5-260628' then 'Seedance 2.5'
  when 'doubao-seedance-2-0-260128' then 'Seedance 2.0'
  when 'doubao-seedance-2-0-fast-260128' then 'Seedance 2.0 Fast'
  when 'doubao-seedance-2-0-mini-260615' then 'Seedance 2.0 Mini'
  else display_name end
where display_name = model_name;
