import axios from 'axios'
import { Message } from 'element-ui'

// 统一 axios 实例：后端所有接口都返回 { code, msg, data }，这里统一解包
const service = axios.create({
  baseURL: '/api',
  timeout: 30000
})

service.interceptors.response.use(
  response => {
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 0) {
        return res.data
      }
      Message.error(res.msg || '请求失败')
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    return res
  },
  error => {
    Message.error('后端服务不可用，请确认后端已启动（8099）：' + (error.message || '网络错误'))
    return Promise.reject(error)
  }
)

export default service