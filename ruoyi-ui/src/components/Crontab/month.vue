<template>
	<el-form size='small'>
		<el-form-item>
			<el-radio v-model='radioValue' :label="1">
				{{ $t('Every month (wildcards: , - * /)') }}
			</el-radio>
		</el-form-item>

		<el-form-item>
			<el-radio v-model='radioValue' :label="2">
				{{ $t('Range from') }}
				<el-input-number v-model='cycle01' :min="1" :max="11" /> -
				<el-input-number v-model='cycle02' :min="cycle01 ? cycle01 + 1 : 2" :max="12" /> {{ $t('month') }}
			</el-radio>
		</el-form-item>

		<el-form-item>
			<el-radio v-model='radioValue' :label="3">
				{{ $t('Starting at') }}
				<el-input-number v-model='average01' :min="1" :max="11" /> {{ $t(', every') }}
				<el-input-number v-model='average02' :min="1" :max="12 - average01 || 0" /> {{ $t('months') }}
			</el-radio>
		</el-form-item>

		<el-form-item>
			<el-radio v-model='radioValue' :label="4">
				{{ $t('Specific months') }}
				<el-select clearable v-model="checkboxList" :placeholder="$t('Multiple selections allowed')" multiple style="width:100%">
					<el-option v-for="item in 12" :key="item" :value="item">{{item}}</el-option>
				</el-select>
			</el-radio>
		</el-form-item>
	</el-form>
</template>

<script>
export default {
	data() {
		return {
			radioValue: 1,
			cycle01: 1,
			cycle02: 2,
			average01: 1,
			average02: 1,
			checkboxList: [],
			checkNum: this.check
		}
	},
	name: 'crontab-month',
	props: ['check', 'cron'],
	methods: {
		// When the radio value changes
		radioChange() {
			switch (this.radioValue) {
				case 1:
					this.$emit('update', 'month', '*')
					break
				case 2:
					this.$emit('update', 'month', this.cycleTotal)
					break
				case 3:
					this.$emit('update', 'month', this.averageTotal)
					break
				case 4:
					this.$emit('update', 'month', this.checkboxString)
					break
			}
		},
		// When either range bound changes
		cycleChange() {
			if (this.radioValue == '2') {
				this.$emit('update', 'month', this.cycleTotal)
			}
		},
		// When either interval value changes
		averageChange() {
			if (this.radioValue == '3') {
				this.$emit('update', 'month', this.averageTotal)
			}
		},
		// checkbox When the value changes
		checkboxChange() {
			if (this.radioValue == '4') {
				this.$emit('update', 'month', this.checkboxString)
			}
		}
	},
	watch: {
		'radioValue': 'radioChange',
		'cycleTotal': 'cycleChange',
		'averageTotal': 'averageChange',
		'checkboxString': 'checkboxChange'
	},
	computed: {
		// Calculate range bounds
		cycleTotal: function () {
			const cycle01 = this.checkNum(this.cycle01, 1, 11)
			const cycle02 = this.checkNum(this.cycle02, cycle01 ? cycle01 + 1 : 2, 12)
			return cycle01 + '-' + cycle02
		},
		// Calculate interval values
		averageTotal: function () {
			const average01 = this.checkNum(this.average01, 1, 11)
			const average02 = this.checkNum(this.average02, 1, 12 - average01 || 0)
			return average01 + '/' + average02
		},
		// Calculate selected checkbox value set
		checkboxString: function () {
			let str = this.checkboxList.join()
			return str == '' ? '*' : str
		}
	}
}
</script>
