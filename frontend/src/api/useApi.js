import { useCallback, useEffect, useState } from 'react'
import { api } from './client.js'

/** Loads a GET endpoint: const { data, error, loading, reload } = useApi('/overview') */
export function useApi(path) {
  const [state, setState] = useState({ data: null, error: null, loading: true })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let current = true
    setState((s) => ({ ...s, error: null, loading: true }))
    api.get(path).then(
      (data) => current && setState({ data, error: null, loading: false }),
      (error) => current && setState({ data: null, error, loading: false }),
    )
    return () => {
      current = false
    }
  }, [path, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  return { ...state, reload }
}
