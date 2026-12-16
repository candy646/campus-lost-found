<template>
  <div class="page">
    <div class="container narrow">
      <div class="panel">
        <div class="panel-head">
          <h2>{{ isEdit ? '编辑信息' : '发布失物 / 招领信息' }}</h2>
          <p>信息提交后需管理员审核，审核通过后展示在首页</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="信息类型" prop="type">
            <el-radio-group v-model="form.type">
              <el-radio-button value="LOST">我丢了东西（失物求助）</el-radio-button>
              <el-radio-button value="FOUND">我捡到东西（招领信息）</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="物品名称" prop="title">
            <el-input v-model="form.title" placeholder="如：学生校园卡、黑色蓝牙耳机" maxlength="80" show-word-limit />
          </el-form-item>

          <div class="row">
            <el-form-item label="物品分类" prop="categoryId" class="row-item">
              <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
                <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="丢失 / 拾获时间" class="row-item">
              <el-date-picker
                v-model="form.happenTime"
                type="datetime"
                placeholder="选择时间"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
          </div>

          <div class="row">
            <el-form-item label="地点" prop="location" class="row-item">
              <el-input v-model="form.location" placeholder="如：第二食堂二楼 / 图书馆四楼自习区" />
            </el-form-item>
            <el-form-item label="联系电话" prop="contact" class="row-item">
              <el-input v-model="form.contact" placeholder="如：13800001234" maxlength="20" />
            </el-form-item>
          </div>

          <el-form-item label="详细描述" prop="description">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="4"
              maxlength="1000"
              show-word-limit
              placeholder="描述外观特征、是否有配件、可核验的信息等"
            />
          </el-form-item>

          <el-form-item label="物品图片（可选，不添加也可以直接提交）">
            <div class="img-actions">
              <el-button class="img-btn" @click="pickCamera">现场拍照</el-button>
              <el-button class="img-btn" @click="pickAlbum">从图库选择</el-button>
            </div>
            <input
              ref="cameraInput"
              type="file"
              accept="image/*"
              capture="environment"
              style="display: none"
              @change="onPickFile"
            />
            <input
              ref="albumInput"
              type="file"
              accept="image/*"
              style="display: none"
              @change="onPickFile"
            />
            <div class="preview-wrap">
              <div v-if="form.imageUrl" class="preview-box">
                <img :src="form.imageUrl" alt="预览" />
                <div class="remove-img" @click="form.imageUrl = ''">移除图片</div>
              </div>
              <div v-else class="preview-hint">
                {{ uploading ? '图片上传中…' : '尚未选择图片，可现场拍照或从手机/电脑图库选择' }}
              </div>
            </div>
          </el-form-item>

          <div class="actions">
            <el-button size="large" @click="router.back()">取消</el-button>
            <el-button type="primary" size="large" :loading="submitting" @click="submit">
              {{ isEdit ? '保存修改' : '提交发布' }}
            </el-button>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { categoryApi, itemApi, uploadApi } from '../api'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const categories = ref([])
const submitting = ref(false)

const editId = computed(() => route.query.id)
const isEdit = computed(() => Boolean(editId.value))

const form = reactive({
  type: 'LOST',
  categoryId: null,
  title: '',
  location: '',
  contact: '',
  description: '',
  happenTime: '',
  imageUrl: ''
})

const rules = {
  type: [{ required: true, message: '请选择信息类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入物品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择物品分类', trigger: 'change' }],
  location: [{ required: true, message: '请输入地点', trigger: 'blur' }],
  contact: [
    { required: true, message: '请填写联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '请填写正确的手机号或座机号', trigger: 'blur' }
  ],
  description: [{ required: true, message: '请填写详细描述', trigger: 'blur' }]
}

function beforeUpload(file) {
  if (!file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}

const cameraInput = ref()
const albumInput = ref()
const uploading = ref(false)

function pickCamera() {
  cameraInput.value?.click()
}

function pickAlbum() {
  albumInput.value?.click()
}

async function onPickFile(e) {
  const input = e.target
  const file = input.files && input.files[0]
  if (!file) return
  if (beforeUpload(file)) {
    uploading.value = true
    try {
      const data = await uploadApi.upload(file)
      form.imageUrl = data.url
      ElMessage.success('图片上传成功')
    } catch (err) {
      ElMessage.error(err.message)
    } finally {
      uploading.value = false
    }
  }
  input.value = ''
}

async function submit() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const payload = { ...form }
      if (isEdit.value) {
        await itemApi.update(editId.value, payload)
        ElMessage.success('修改成功，等待管理员重新审核')
      } else {
        await itemApi.create(payload)
        ElMessage.success('发布成功，等待管理员审核')
      }
      router.push('/my')
    } catch (e) {
      ElMessage.error(e.message)
    } finally {
      submitting.value = false
    }
  })
}

onMounted(async () => {
  categories.value = await categoryApi.list()
  if (isEdit.value) {
    const item = await itemApi.detail(editId.value)
    Object.assign(form, {
      type: item.type,
      categoryId: item.categoryId,
      title: item.title,
      location: item.location,
      contact: item.contact || '',
      description: item.description,
      happenTime: item.happenTime ? item.happenTime.replace('T', ' ').slice(0, 19) : '',
      imageUrl: item.imageUrl || ''
    })
  }
})
</script>

<style scoped>
.narrow {
  max-width: 760px;
}
.panel {
  margin-top: 30px;
  background: #fff;
  border-radius: 16px;
  padding: 30px 32px;
  box-shadow: 0 10px 30px rgba(28, 45, 90, 0.08);
}
.panel-head {
  margin-bottom: 22px;
}
.panel-head h2 {
  font-size: 22px;
  margin-bottom: 6px;
}
.panel-head p {
  font-size: 13.5px;
  color: var(--gray);
}
.row {
  display: flex;
  gap: 18px;
}
.row-item {
  flex: 1;
}
.img-actions {
  display: flex;
  gap: 12px;
  width: 100%;
}
.img-btn {
  border-radius: 8px;
}
.preview-wrap {
  margin-top: 12px;
  width: 100%;
}
.preview-box {
  width: 230px;
}
.preview-box img {
  width: 230px;
  height: 156px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid #e6ebf5;
  display: block;
}
.preview-hint {
  width: 100%;
  padding: 26px 16px;
  border: 1px dashed #d3daea;
  border-radius: 10px;
  background: #fbfcfe;
  color: #98a1b3;
  font-size: 12.5px;
  text-align: center;
}
.upload-box {
  width: 220px;
  height: 150px;
  border: 1px dashed #d3daea;
  border-radius: 10px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fbfcfe;
  transition: border-color 0.2s;
}
.upload-box:hover {
  border-color: var(--primary);
}
.upload-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.upload-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: #98a1b3;
  font-size: 12.5px;
}
.plus {
  font-size: 26px;
  color: #b7c1d4;
}
.remove-img {
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--pink);
  cursor: pointer;
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 10px;
}
</style>
