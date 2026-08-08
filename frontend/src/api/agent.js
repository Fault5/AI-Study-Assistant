import request from './request'

// 后端 AgentExecutor 的 ReAct 循环预算是 60s（MAX_EXECUTION_MS），
// 多轮工具调用下单次请求耗时接近该上限属正常情况，这里单独放宽超时，
// 避免沿用全局 30s 默认值导致后端仍在预算内工作时前端已提前判定失败。
export const agentChatApi = (data) => request.post('/agent/chat', data, { timeout: 65000 })
