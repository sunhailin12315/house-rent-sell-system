import { useEffect, useState } from 'react'
import { Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import { portalApi } from '../api/portal'
import { orderApi } from '../api/order'
import { useAuth } from '../context/AuthContext'
import { toast } from '../api/request'
import EmptyState from '../components/EmptyState'
import { toWan } from '../utils/format'

/** 确认订单：房源快照卡 + 联系人预填 + 金额只读（防篡改，服务端默认覆盖）+ 备注 */
export default function OrderConfirm() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const { loaded, isLogin, user } = useAuth()
  const category = params.get('category') === 'sell' ? 'sell' : 'lease'
  const id = params.get('id')

  const [house, setHouse] = useState(null)
  const [form, setForm] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    portalApi.house(category, id).then((r) => setHouse(r.data)).catch(() => {})
  }, [category, id])

  useEffect(() => {
    if (house) {
      setForm({
        userName: user?.nickName || user?.userName || '',
        userMobile: user?.mobile || '',
        leaseStart: '',
        leaseEnd: '',
        userRemark: ''
      })
    }
  }, [house, user])

  if (!loaded) return null
  if (!isLogin) return <Navigate to={`/login?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`} replace />

  if (!house || !form) {
    return <div className="mx-auto max-w-[900px] px-4 py-16"><EmptyState text="房源信息加载中或已下架" /></div>
  }

  const isLease = category === 'lease'
  const amount = Number(house.houseMoney) || 0

  const submit = () => {
    if (!form.userName.trim() || !/^1[3-9]\d{9}$/.test(form.userMobile.trim())) {
      toast('请填写联系人姓名与有效手机号')
      return
    }
    if (isLease && (!form.leaseStart || !form.leaseEnd)) {
      toast('请选择租期')
      return
    }
    setSubmitting(true)
    const payload = {
      houseId: Number(id),
      userName: form.userName.trim(),
      userMobile: form.userMobile.trim(),
      userRemark: form.userRemark
    }
    if (isLease) {
      payload.leaseStart = form.leaseStart
      payload.leaseEnd = form.leaseEnd
    }
    const call = isLease ? orderApi.leaseCreate : orderApi.sellCreate
    call(payload)
      .then(() => {
        toast('订单已提交，等待卖方审核', 'ok')
        navigate('/user/orders')
      })
      .catch(() => {})
      .finally(() => setSubmitting(false))
  }

  return (
    <div className="mx-auto w-full max-w-[900px] px-4 py-8">
      <h1 className="text-2xl font-bold text-ink-1">确认订单</h1>
      <p className="mt-1 text-xs text-ink-3">下单时固化房源快照，卖方后续修改不影响本订单</p>

      {/* 快照卡 */}
      <div className="card mt-5 flex gap-4 p-4">
        <div className="h-[90px] w-[120px] shrink-0 overflow-hidden rounded-lg bg-tint">
          {house.imageUrl && <img src={house.imageUrl} alt="" className="h-full w-full object-cover" />}
        </div>
        <div className="min-w-0 flex-1">
          <div className="truncate text-[15px] font-medium text-ink-1">{house.address}</div>
          <div className="mt-1 text-xs text-ink-2">
            {[house.layout, house.houseSize != null ? `${house.houseSize}㎡` : '', house.orientation, house.decoration].filter(Boolean).join(' · ')}
          </div>
          <div className="mt-1.5 text-lg font-extrabold tabular-nums text-price">
            {isLease ? `¥${amount.toLocaleString()}/月` : `¥${toWan(amount)}万`}
          </div>
        </div>
      </div>

      {/* 表单 */}
      <div className="card mt-5 flex flex-col gap-4 p-6">
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="text-xs text-ink-2">
            {isLease ? '租客' : '买家'}姓名
            <input className="input-box mt-1" value={form.userName} onChange={(e) => setForm({ ...form, userName: e.target.value })} />
          </label>
          <label className="text-xs text-ink-2">
            联系电话
            <input className="input-box mt-1" value={form.userMobile} placeholder="11 位手机号" onChange={(e) => setForm({ ...form, userMobile: e.target.value })} />
          </label>
          {isLease && (
            <>
              <label className="text-xs text-ink-2">
                租期开始
                <input type="date" className="input-box mt-1" value={form.leaseStart} onChange={(e) => setForm({ ...form, leaseStart: e.target.value })} />
              </label>
              <label className="text-xs text-ink-2">
                租期结束
                <input type="date" className="input-box mt-1" value={form.leaseEnd} onChange={(e) => setForm({ ...form, leaseEnd: e.target.value })} />
              </label>
            </>
          )}
        </div>
        <div className="flex items-center justify-between rounded-lg bg-input px-4 py-3">
          <span className="text-xs text-ink-2">支付金额（{isLease ? '首月租金' : '售价'}，服务端默认，不可改）</span>
          <span className="text-base font-bold tabular-nums text-price">¥{isLease ? amount.toLocaleString() : toWan(amount) + '万'}</span>
        </div>
        <label className="text-xs text-ink-2">
          备注/要求
          <textarea className="input-box mt-1 h-16 py-2" value={form.userRemark} placeholder="其他要求（选填）" onChange={(e) => setForm({ ...form, userRemark: e.target.value })} />
        </label>
        <button type="button" disabled={submitting} className="btn-primary h-11 w-full text-[15px]" onClick={submit}>
          {submitting ? '提交中…' : '提交订单'}
        </button>
        <p className="text-center text-xs text-ink-3">提交后进入「待审核」，卖方审核通过后即可支付</p>
      </div>
    </div>
  )
}