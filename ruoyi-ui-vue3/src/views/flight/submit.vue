<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>飞行申请提交</span>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-alert
          class="mb10"
          type="info"
          show-icon
          :closable="false"
          title="仅「项目部」成员可提交：账号须挂在部门树末端（总公司→分公司→项目部），管理员/项目经理/总部审批员不可提交。"
        />
        <el-form-item label="任务名称" prop="taskInfoId">
          <el-input v-model="form.taskInfoId" placeholder="先暂用任务ID，占位"></el-input>
          <!-- 之后可以改成从主系统任务列表下拉选择 -->
        </el-form-item>

        <el-form-item label="申请理由" prop="applyReason">
          <el-input
            v-model="form.applyReason"
            type="textarea"
            :rows="4"
            placeholder="请输入本次飞行的目的、区域、注意事项等"
          />
        </el-form-item>

        <el-form-item label="计划时间" prop="planStartTime">
          <el-date-picker
            v-model="form.planStartTime"
            type="datetime"
            placeholder="请选择计划开始时间"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>

        <el-form-item label="预计时长" prop="planDurationHours">
          <el-input-number v-model="form.planDurationHours" :min="1" :max="10" /> 小时
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="onSubmit" :loading="submitting">提交申请</el-button>
          <el-button @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup name="FlightSubmit">
import { ref, reactive, getCurrentInstance } from 'vue'
import { useRouter } from 'vue-router'
import { submitApplication } from '@/api/flight/application'

const router = useRouter()
const { proxy } = getCurrentInstance()
const formRef = ref()
const submitting = ref(false)

const form = reactive({
  taskInfoId: '',
  applyReason: '',
  planStartTime: '',
  planDurationHours: 1
})

const rules = {
  taskInfoId: [{ required: true, message: '请选择任务', trigger: 'blur' }],
  applyReason: [{ required: true, message: '请填写申请理由', trigger: 'blur' }],
  planStartTime: [{ required: true, message: '请选择计划时间', trigger: 'change' }],
  planDurationHours: [{ required: true, message: '请填写预计时长', trigger: 'change' }]
}

function onSubmit() {
  formRef.value.validate(valid => {
    if (!valid) {
      return
    }
    submitting.value = true
    // 提交纯对象，避免 reactive 代理导致序列化或后端接收异常
    const payload = {
      taskInfoId: form.taskInfoId || '',
      applyReason: form.applyReason || '',
      planStartTime: form.planStartTime || null,
      // 后端仍按“分钟”存储，这里把“小时”换算成分钟提交
      planDuration: form.planDurationHours == null ? 60 : Number(form.planDurationHours) * 60
    }
    submitApplication(payload)
      .then(() => {
        proxy.$modal.msgSuccess('提交成功：先由项目经理（二级）审批，再由总部管理员（一级）审批，全部通过后可执行')
        // 跳转到“我的申请”页面，让飞行员立即看到自己的申请记录
        router.push('/system/flight/my-applications')
      })
      .catch(() => {})
      .finally(() => {
        submitting.value = false
      })
  })
}

function onReset() {
  form.taskInfoId = ''
  form.applyReason = ''
  form.planStartTime = ''
  form.planDurationHours = 1
}
</script>

