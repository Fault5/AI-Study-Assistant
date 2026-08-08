import request from './request'

/** 今日计划（无则自动生成）——首页主入口 */
export const getTodayPlanApi = () => request.get('/plan/today')

/** 手动生成某天计划 */
export const generatePlanApi = (params = {}) => request.post('/plan/generate', null, { params })

/** 历史计划 */
export const getPlanHistoryApi = (params = {}) => request.get('/plan/history', { params })

/** 标记计划明细项完成/跳过 */
export const updatePlanItemStatusApi = (itemId, status) => request.patch(`/plan/items/${itemId}/status`, null, { params: { status } })
