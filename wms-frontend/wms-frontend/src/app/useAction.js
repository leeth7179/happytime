import { useDispatch, useSelector } from 'react-redux';
import { errorMessage } from '../api/client';
import { refreshAll } from './dataSlice';
import { say, setBusy } from './uiSlice';

/** API 호출 → 결과 안내 → 데이터 새로고침. 성공하면 true */
export function useAction() {
  const dispatch = useDispatch();
  const busy = useSelector((s) => s.ui.busy);

  const run = async (call, success = '처리했습니다') => {
    dispatch(setBusy(true));
    try {
      const result = await call();
      await dispatch(refreshAll());
      dispatch(say({ message: typeof success === 'function' ? success(result.data) : success }));
      return true;
    } catch (error) {
      dispatch(say({ message: errorMessage(error), bad: true }));
      return false;
    } finally {
      dispatch(setBusy(false));
    }
  };
  return { run, busy };
}
