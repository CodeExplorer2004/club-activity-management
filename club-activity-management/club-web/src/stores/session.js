import { reactive } from 'vue'

const TOKEN_KEY = 'club_token'
const USER_KEY = 'club_user'

/** localStorage 不可用时（如隐私模式或测试环境）使用的内存降级存储。 */
function fallbackStorage() {
  const values = new Map()
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: (key) => values.delete(key),
  }
}

/**
 * 创建一个很小的会话仓库。
 *
 * MVP 不引入 Pinia，是因为这里只共享 token 和当前用户。等状态明显增多后再引入
 * 状态管理库，比为了“技术栈完整”提前增加抽象更容易学习。
 */
export function createSessionStore(storage) {
  const targetStorage = storage ?? globalThis.localStorage ?? fallbackStorage()
  let storedUser = null
  try {
    storedUser = JSON.parse(targetStorage.getItem(USER_KEY) || 'null')
  } catch {
    targetStorage.removeItem(USER_KEY)
  }

  const state = reactive({
    token: targetStorage.getItem(TOKEN_KEY) || '',
    user: storedUser,
  })

  function login(token, user) {
    state.token = token
    state.user = user
    targetStorage.setItem(TOKEN_KEY, token)
    targetStorage.setItem(USER_KEY, JSON.stringify(user))
  }

  function logout() {
    state.token = ''
    state.user = null
    targetStorage.removeItem(TOKEN_KEY)
    targetStorage.removeItem(USER_KEY)
  }

  function hasRole(role) {
    return state.user?.roles?.includes(role) ?? false
  }

  return { state, login, logout, hasRole }
}

export const session = createSessionStore()
