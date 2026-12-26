import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Modal, message, Select, Upload,
  Popconfirm, Row, Col, Result, InputNumber, Drawer, Image, Descriptions, DatePicker, Divider
} from 'antd'
import {
  PlusOutlined, SearchOutlined, ReloadOutlined, EditOutlined, DeleteOutlined,
  UploadOutlined, DownloadOutlined, PictureOutlined, EyeOutlined, ShoppingCartOutlined,
  CalendarOutlined, ArrowUpOutlined, ArrowDownOutlined, MessageOutlined
} from '@ant-design/icons'
import dayjs from 'dayjs'
import { useNavigate } from 'react-router-dom'
import { leaseApi, communityApi, leaseOrderApi, appointmentApi, uploadFile } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'
import { LISTING_STATUS, LEASE_TYPE, HOUSE_TYPES, DECORATIONS, ORIENTATIONS, tagOf } from '../../../utils/dict'

/**
 * 租房房源管理：
 * - 员工（管理员/经纪人）：CRUD、上下架、图片管理、Excel 导入导出、审核状态筛选
 * - 会员：浏览已上架房源、下单（order:lease:add）、预约看房（order:appointment:add）
 */
export default function LeasePage() {
  const { hasPerm, roles, user: me } = useAuth()
  const navigate = useNavigate()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()
  const [communities, setCommunities] = useState([])

  const [editOpen, setEditOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [editForm] = Form.useForm()
  const [mainImage, setMainImage] = useState('')
  const [saving, setSaving] = useState(false)

  const [imgOpen, setImgOpen] = useState(false)
  const [imgTarget, setImgTarget] = useState(null)
  const [imgList, setImgList] = useState([])

  const [detail, setDetail] = useState(null)

  const [orderOpen, setOrderOpen] = useState(false)
  const [orderTarget, setOrderTarget] = useState(null)
  const [orderForm] = Form.useForm()

  const [apptOpen, setApptOpen] = useState(false)
  const [apptTarget, setApptTarget] = useState(null)
  const [apptForm] = Form.useForm()

  const [importOpen, setImportOpen] = useState(false)

  const isStaff = hasPerm('listing:lease:edit') || hasPerm('listing:lease:status')

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await leaseApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('listing:lease:list')) {
      load(query)
      communityApi.all().then((res) => setCommunities(res.data || [])).catch(() => {})
    }
  }, [query, load, hasPerm])

  if (!hasPerm('listing:lease:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问房源列表" />
  }

  const communityOptions = communities.map((c) => ({ value: c.id, label: c.name }))

  const onSearch = (values) => setQuery({ ...values, pageNum: 1, pageSize: query.pageSize })
  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  // ---- 新增/编辑 ----
  const openAdd = () => {
    setEditingId(null)
    setMainImage('')
    editForm.resetFields()
    editForm.setFieldsValue({ status: 1, type: 0, houseType: '住宅', decoration: '简装', orientation: '南' })
    setEditOpen(true)
  }

  const openEdit = (record) => {
    setEditingId(record.id)
    setMainImage(record.imageUrl || '')
    editForm.setFieldsValue(record)
    setEditOpen(true)
  }

  const onSave = async () => {
    const values = await editForm.validateFields()
    setSaving(true)
    try {
      const payload = { ...values, imageUrl: mainImage }
      if (editingId) {
        await leaseApi.edit({ id: editingId, ...payload })
        message.success('修改成功')
      } else {
        await leaseApi.add(payload)
        message.success('新增成功')
      }
      setEditOpen(false)
      load(query)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (ids) => {
    await leaseApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  const onChangeStatus = async (record, target) => {
    await leaseApi.changeStatus({ id: record.id, status: target })
    message.success(target === 1 ? '已上架' : '已下架')
    load(query)
  }

  // ---- 图片管理 ----
  const openImages = async (record) => {
    setImgTarget(record)
    setImgOpen(true)
    const res = await leaseApi.images(record.id)
    setImgList(res.data || [])
  }

  const reloadImages = async () => {
    const res = await leaseApi.images(imgTarget.id)
    setImgList(res.data || [])
  }

  const onUploadImage = async (file) => {
    const res = await uploadFile(file)
    const urls = imgList.map((i) => i.url)
    urls.push(res.data)
    await leaseApi.saveImages({ houseId: imgTarget.id, urls })
    message.success('图片已添加')
    reloadImages()
  }

  const onDeleteImage = async (id) => {
    await leaseApi.deleteImage(id)
    message.success('图片已删除')
    reloadImages()
  }

  // ---- 详情 ----
  const openDetail = async (record) => {
    const res = await leaseApi.get(record.id)
    setDetail(res.data)
  }

  // ---- 会员下单 ----
  const openOrder = (record) => {
    setOrderTarget(record)
    orderForm.resetFields()
    orderForm.setFieldsValue({
      userName: me?.nickname || me?.username,
      userMobile: me?.mobile,
      leaseStart: dayjs(),
      leaseEnd: dayjs().add(1, 'year')
    })
    setOrderOpen(true)
  }

  const onOrder = async () => {
    const values = await orderForm.validateFields()
    await leaseOrderApi.add({
      houseId: orderTarget.id,
      userName: values.userName,
      userMobile: values.userMobile,
      leaseStart: values.leaseStart ? values.leaseStart.format('YYYY-MM-DD') : null,
      leaseEnd: values.leaseEnd ? values.leaseEnd.format('YYYY-MM-DD') : null,
      userRemark: values.userRemark
    })
    message.success('下单成功，请等待经纪人审核，可在「租房订单」中查看/支付')
    setOrderOpen(false)
  }

  // ---- 会员预约看房 ----
  const openAppt = (record) => {
    setApptTarget(record)
    apptForm.resetFields()
    apptForm.setFieldsValue({
      appointTime: dayjs().add(1, 'day').startOf('day').add(10, 'hour'),
      contactName: me?.nickname || me?.username,
      contactMobile: me?.mobile
    })
    setApptOpen(true)
  }

  const onAppt = async () => {
    const values = await apptForm.validateFields()
    await appointmentApi.add({
      houseId: apptTarget.id,
      houseKind: 'lease',
      appointTime: values.appointTime.format('YYYY-MM-DD HH:mm:ss'),
      contactName: values.contactName,
      contactMobile: values.contactMobile,
      remark: values.remark
    })
    message.success('预约成功，经纪人确认后即可查看联系方式')
    setApptOpen(false)
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    { title: '小区', dataIndex: 'communityName', width: 130, ellipsis: true },
    { title: '房产地址', dataIndex: 'address', width: 220, ellipsis: true },
    { title: '户型', dataIndex: 'layout', width: 110 },
    { title: '面积', dataIndex: 'houseSize', width: 80, render: (v) => (v != null ? `${v}㎡` : '-') },
    {
      title: '月租', dataIndex: 'houseMoney', width: 100,
      render: (v) => (v != null ? <b style={{ color: '#cf1322' }}>{Number(v).toLocaleString()}元</b> : '-')
    },
    { title: '楼层', key: 'floor', width: 80, render: (_, r) => (r.floor != null ? `${r.floor}/${r.totalFloor ?? '?'}层` : '-') },
    { title: '朝向', dataIndex: 'orientation', width: 70 },
    { title: '装修', dataIndex: 'decoration', width: 70 },
    { title: '房东', dataIndex: 'houseOwner', width: 90 },
    {
      title: '状态', dataIndex: 'status', width: 90,
      render: (v) => { const t = tagOf(LISTING_STATUS, v); return <Tag color={t.color}>{t.text}</Tag> }
    },
    {
      title: '租况', dataIndex: 'type', width: 80,
      render: (v) => { const t = tagOf(LEASE_TYPE, v); return <Tag color={t.color}>{t.text}</Tag> }
    },
    {
      title: '操作', key: 'action', width: 260, fixed: 'right',
      render: (_, record) => (
        <Space size={2} wrap>
          <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => openDetail(record)}>详情</Button>
          <PermButton perm="listing:lease:edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>编辑</PermButton>
          <Button type="link" size="small" icon={<PictureOutlined />} onClick={() => openImages(record)}>图片</Button>
          {record.status === 1 && record.type === 0 && hasPerm('order:lease:add') && (
            <PermButton perm="order:lease:add" type="link" size="small" icon={<ShoppingCartOutlined />} onClick={() => openOrder(record)}>下单</PermButton>
          )}
          {record.status === 1 && hasPerm('order:appointment:add') && (
            <PermButton perm="order:appointment:add" type="link" size="small" icon={<CalendarOutlined />} onClick={() => openAppt(record)}>预约</PermButton>
          )}
          {record.status === 1 && record.sellerId && roles.includes('MEMBER') && hasPerm('chat:conversation:add') && (
            <Button type="link" size="small" icon={<MessageOutlined />}
              onClick={() => navigate(`/chat?target=${record.sellerId}&houseId=${record.id}&houseKind=lease`)}>联系卖家</Button>
          )}
          {record.status === 1 && (
            <Popconfirm title="确定下架该房源？" onConfirm={() => onChangeStatus(record, 3)} okText="下架" cancelText="取消">
              <PermButton perm="listing:lease:status" type="link" size="small" icon={<ArrowDownOutlined />}>下架</PermButton>
            </Popconfirm>
          )}
          {record.status === 3 && (
            <Popconfirm title="确定重新上架？" onConfirm={() => onChangeStatus(record, 1)} okText="上架" cancelText="取消">
              <PermButton perm="listing:lease:status" type="link" size="small" icon={<ArrowUpOutlined />}>上架</PermButton>
            </Popconfirm>
          )}
          <Popconfirm title={`确定删除房源【${record.address}】？`} onConfirm={() => onDelete([record.id])} okText="删除" cancelText="取消">
            <PermButton perm="listing:lease:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="communityId" label="小区">
            <Select placeholder="全部" allowClear style={{ width: 150 }} options={communityOptions} showSearch optionFilterProp="label" />
          </Form.Item>
          <Form.Item name="address" label="地址">
            <Input placeholder="地址关键字" allowClear style={{ width: 140 }} />
          </Form.Item>
          <Form.Item name="layout" label="户型">
            <Input placeholder="如 3室" allowClear style={{ width: 100 }} />
          </Form.Item>
          <Form.Item name="decoration" label="装修">
            <Select placeholder="全部" allowClear style={{ width: 90 }} options={DECORATIONS.map((d) => ({ value: d, label: d }))} />
          </Form.Item>
          {isStaff && (
            <>
              <Form.Item name="status" label="状态">
                <Select placeholder="全部" allowClear style={{ width: 100 }}
                  options={Object.entries(LISTING_STATUS).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
              </Form.Item>
              <Form.Item name="type" label="租况">
                <Select placeholder="全部" allowClear style={{ width: 90 }}
                  options={Object.entries(LEASE_TYPE).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
              </Form.Item>
            </>
          )}
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>搜索</Button>
              <Button icon={<ReloadOutlined />} onClick={onReset}>重置</Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>

      <Card size="small">
        <Space style={{ marginBottom: 12 }}>
          <PermButton perm="listing:lease:add" type="primary" icon={<PlusOutlined />} onClick={openAdd}>新增房源</PermButton>
          <PermButton perm="listing:lease:import" icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>导入</PermButton>
          <PermButton perm="listing:lease:export" icon={<DownloadOutlined />} onClick={() => {
            const { pageNum, pageSize, ...rest } = searchForm.getFieldsValue()
            leaseApi.exportExcel(rest)
          }}>导出</PermButton>
        </Space>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          scroll={{ x: 1600 }}
          pagination={{
            current: query.pageNum,
            pageSize: query.pageSize,
            total,
            showSizeChanger: true,
            showTotal: (t) => `共 ${t} 套`,
            onChange: (pageNum, pageSize) => setQuery((prev) => ({ ...prev, pageNum, pageSize }))
          }}
        />
      </Card>

      {/* 新增/编辑房源 */}
      <Modal
        title={editingId ? '编辑租房房源' : '新增租房房源'}
        open={editOpen}
        onOk={onSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        destroyOnClose
        width={760}
      >
        <Form form={editForm} layout="vertical">
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="communityId" label="所属小区" rules={[{ required: true, message: '请选择小区' }]}>
                <Select placeholder="选择小区" options={communityOptions} showSearch optionFilterProp="label" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="address" label="房产地址" rules={[{ required: true, message: '请输入地址' }]}>
                <Input placeholder="如：万科城市花园1栋2单元1501" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="houseMoney" label="租金（元/月）" rules={[{ required: true, message: '请输入租金' }]}>
                <InputNumber min={0} style={{ width: '100%' }} placeholder="2800" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="initMoney" label="押金（元）">
                <InputNumber min={0} style={{ width: '100%' }} placeholder="2800" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="houseSize" label="面积（㎡）">
                <InputNumber min={0} style={{ width: '100%' }} placeholder="89.5" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="houseType" label="房产类型">
                <Select options={HOUSE_TYPES.map((t) => ({ value: t, label: t }))} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="layout" label="户型">
                <Input placeholder="如：3室2厅1卫" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="decoration" label="装修">
                <Select options={DECORATIONS.map((d) => ({ value: d, label: d }))} />
              </Form.Item>
            </Col>
            <Col span={6}>
              <Form.Item name="floor" label="所在楼层">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={6}>
              <Form.Item name="totalFloor" label="总楼层">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={6}>
              <Form.Item name="orientation" label="朝向">
                <Select options={ORIENTATIONS.map((o) => ({ value: o, label: o }))} />
              </Form.Item>
            </Col>
            <Col span={6}>
              <Form.Item name="houseOwner" label="房东姓名">
                <Input placeholder="房东姓名" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="mobile" label="联系电话" rules={[{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
                <Input placeholder="联系电话" allowClear />
              </Form.Item>
            </Col>
            <Col span={isStaff ? 6 : 12}>
              {isStaff && (
                <Form.Item name="status" label="上架状态">
                  <Select options={Object.entries(LISTING_STATUS).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
                </Form.Item>
              )}
            </Col>
            <Col span={isStaff ? 6 : 12}>
              {isStaff && (
                <Form.Item name="type" label="租况">
                  <Select options={Object.entries(LEASE_TYPE).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
                </Form.Item>
              )}
            </Col>
            <Col span={24}>
              <Form.Item label="主图">
                <Space align="start">
                  {mainImage && <Image src={mainImage} width={100} height={70} style={{ objectFit: 'cover' }} />}
                  <Upload
                    accept="image/*"
                    showUploadList={false}
                    beforeUpload={(file) => {
                      uploadFile(file).then((res) => {
                        editForm.setFieldsValue({ imageUrl: res.data })
                        setMainImage(res.data)
                        message.success('主图已上传')
                      })
                      return false
                    }}
                  >
                    <Button icon={<UploadOutlined />}>上传主图</Button>
                  </Upload>
                </Space>
                <Form.Item name="imageUrl" hidden><Input /></Form.Item>
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="description" label="房源描述">
                <Input.TextArea rows={2} placeholder="南北通透，家电齐全，拎包入住…" />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="remark" label="备注">
                <Input.TextArea rows={1} />
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>

      {/* 图片管理抽屉 */}
      <Drawer
        title={`房源图片：${imgTarget?.address || ''}`}
        open={imgOpen}
        onClose={() => setImgOpen(false)}
        width={520}
      >
        <Space direction="vertical" style={{ width: '100%' }}>
          {hasPerm('listing:lease:edit') && (
            <Upload accept="image/*" showUploadList={false} beforeUpload={(file) => {
              onUploadImage(file)
              return false
            }}>
              <Button icon={<UploadOutlined />}>添加图片</Button>
            </Upload>
          )}
          <Image.PreviewGroup>
            <Space wrap>
              {imgList.length === 0 && <span style={{ color: '#999' }}>暂无图片（主图在编辑表单中上传）</span>}
              {imgList.map((img) => (
                <div key={img.id} style={{ position: 'relative' }}>
                  <Image src={img.url} width={110} height={80} style={{ objectFit: 'cover', borderRadius: 6 }} />
                  {hasPerm('listing:lease:edit') && (
                    <Popconfirm title="删除该图片？" onConfirm={() => onDeleteImage(img.id)}>
                      <Button danger size="small" type="text" style={{ position: 'absolute', top: 0, right: 0 }}>×</Button>
                    </Popconfirm>
                  )}
                </div>
              ))}
            </Space>
          </Image.PreviewGroup>
        </Space>
      </Drawer>

      {/* 详情抽屉 */}
      <Drawer title={`房源详情 #${detail?.id ?? ''}`} open={!!detail} onClose={() => setDetail(null)} width={560}>
        {detail && (
          <>
            {(detail.imageUrl || (detail.imageUrls && detail.imageUrls.length > 0)) && (
              <Image.PreviewGroup>
                <Space wrap style={{ marginBottom: 16 }}>
                  {detail.imageUrl && <Image src={detail.imageUrl} width={160} height={110} style={{ objectFit: 'cover' }} />}
                  {(detail.imageUrls || []).filter((u) => u !== detail.imageUrl).map((u) => (
                    <Image key={u} src={u} width={110} height={80} style={{ objectFit: 'cover' }} />
                  ))}
                </Space>
              </Image.PreviewGroup>
            )}
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="小区">{detail.communityName || '-'}</Descriptions.Item>
              <Descriptions.Item label="类型/户型">{detail.houseType || '-'} / {detail.layout || '-'}</Descriptions.Item>
              <Descriptions.Item label="月租">{detail.houseMoney != null ? `${Number(detail.houseMoney).toLocaleString()} 元` : '-'}</Descriptions.Item>
              <Descriptions.Item label="押金">{detail.initMoney != null ? `${Number(detail.initMoney).toLocaleString()} 元` : '-'}</Descriptions.Item>
              <Descriptions.Item label="面积">{detail.houseSize != null ? `${detail.houseSize} ㎡` : '-'}</Descriptions.Item>
              <Descriptions.Item label="楼层">{detail.floor != null ? `${detail.floor}/${detail.totalFloor ?? '?'} 层` : '-'}</Descriptions.Item>
              <Descriptions.Item label="朝向">{detail.orientation || '-'}</Descriptions.Item>
              <Descriptions.Item label="装修">{detail.decoration || '-'}</Descriptions.Item>
              <Descriptions.Item label="房东">{detail.houseOwner || '-'}</Descriptions.Item>
              <Descriptions.Item label="电话">{detail.mobile || '-'}</Descriptions.Item>
              <Descriptions.Item label="状态">
                <Tag color={tagOf(LISTING_STATUS, detail.status).color}>{tagOf(LISTING_STATUS, detail.status).text}</Tag>
              </Descriptions.Item>
              <Descriptions.Item label="租况">
                <Tag color={tagOf(LEASE_TYPE, detail.type).color}>{tagOf(LEASE_TYPE, detail.type).text}</Tag>
              </Descriptions.Item>
              <Descriptions.Item label="地址" span={2}>{detail.address}</Descriptions.Item>
              <Descriptions.Item label="描述" span={2}>{detail.description || '-'}</Descriptions.Item>
            </Descriptions>
          </>
        )}
      </Drawer>

      {/* 会员下单 */}
      <Modal
        title={`租住下单：${orderTarget?.address || ''}`}
        open={orderOpen}
        onOk={onOrder}
        onCancel={() => setOrderOpen(false)}
        destroyOnClose
      >
        <Form form={orderForm} layout="vertical">
          <Form.Item name="userName" label="租客姓名" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="userMobile" label="联系电话" rules={[{ required: true, pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
            <Input />
          </Form.Item>
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="leaseStart" label="租期开始" rules={[{ required: true, message: '请选择' }]}>
                <DatePicker style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="leaseEnd" label="租期结束" rules={[{ required: true, message: '请选择' }]}>
                <DatePicker style={{ width: '100%' }} />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item name="userRemark" label="备注/要求">
            <Input.TextArea rows={2} placeholder="如：希望家具齐全、可养宠物…" />
          </Form.Item>
          <div style={{ color: '#999', fontSize: 12 }}>
            月租参考：{orderTarget?.houseMoney != null ? Number(orderTarget.houseMoney).toLocaleString() : '-'} 元（下单后由经纪人审核，审核通过后支付）
          </div>
        </Form>
      </Modal>

      {/* 会员预约看房 */}
      <Modal
        title={`预约看房：${apptTarget?.address || ''}`}
        open={apptOpen}
        onOk={onAppt}
        onCancel={() => setApptOpen(false)}
        destroyOnClose
      >
        <Form form={apptForm} layout="vertical">
          <Form.Item name="appointTime" label="预约时间" rules={[{ required: true, message: '请选择时间' }]}>
            <DatePicker showTime style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="contactName" label="联系人" rules={[{ required: true, message: '请输入联系人' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="contactMobile" label="联系电话" rules={[{ required: true, pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>

      {/* 导入 */}
      <Modal title="导入租房房源" open={importOpen} onCancel={() => setImportOpen(false)} footer={null} destroyOnClose>
        <Upload
          accept=".xlsx,.xls"
          showUploadList={false}
          beforeUpload={(file) => {
            leaseApi.importExcel(file).then((res) => {
              message.success(res.data || '导入成功')
              setImportOpen(false)
              load(query)
            })
            return false
          }}
        >
          <Button icon={<UploadOutlined />}>选择 Excel 文件上传</Button>
        </Upload>
        <div style={{ color: '#999', marginTop: 12, fontSize: 12 }}>
          表头需包含：小区名称/房产地址/租金(元/月)/押金(元)/面积(㎡)/房产类型/户型/所在楼层/总楼层/朝向/装修/房东姓名/联系电话/房源描述。
          小区须已存在；任一行校验失败将整体拒绝。建议先「导出」一份作为模板。
        </div>
      </Modal>
    </div>
  )
}